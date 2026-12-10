package LLD_CaseStudies.BookMyShowNew;

import LLD_CaseStudies.BookMyShowNew.Enums.Genre;
import LLD_CaseStudies.BookMyShowNew.Enums.Language;
import LLD_CaseStudies.BookMyShowNew.Enums.PaymentMethod;
import LLD_CaseStudies.BookMyShowNew.Enums.PaymentStatus;
import LLD_CaseStudies.BookMyShowNew.Enums.SeatCategory;
import LLD_CaseStudies.BookMyShowNew.Service.*;
import LLD_CaseStudies.BookMyShowNew.models.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * A story that exercises the whole system. Start reading here:
 * set up a city and a show, connect the parts, then try nine situations.
 */
public class BookMyShowNewMain {

    /**
     * What: builds the data, wires the services together and runs the nine scenarios.
     * Why:  to see every rule working without a UI or a database.
     */
    public static void main(String[] args) throws Exception {
        DemoClock clock = new DemoClock();

        // ---------- catalog ----------
        Screen screen = new Screen("SC1", "Screen 1", List.of(
                new Seat("A1", "A1", SeatCategory.PLATINUM),
                new Seat("A2", "A2", SeatCategory.PLATINUM),
                new Seat("B1", "B1", SeatCategory.GOLD),
                new Seat("B2", "B2", SeatCategory.GOLD),
                new Seat("C1", "C1", SeatCategory.SILVER),
                new Seat("C2", "C2", SeatCategory.SILVER)));
        Theatre theatre = new Theatre("T1", "PVR Forum", List.of(screen));
        City city = new City("BLR", "Bengaluru", List.of(theatre));
        Movie movie = new Movie("M1", "Interstellar", Language.ENGLISH, Genre.DRAMA,
                Duration.ofMinutes(169));
        Map<SeatCategory, BigDecimal> prices = Map.of(
                SeatCategory.PLATINUM, BigDecimal.valueOf(500),
                SeatCategory.GOLD, BigDecimal.valueOf(350),
                SeatCategory.SILVER, BigDecimal.valueOf(200));

        CatalogService catalog = new CatalogService();
        catalog.addCity(city);
        LocalDateTime inThreeDays = LocalDateTime.now(clock).plusDays(3)
                .withHour(18).withMinute(0).withSecond(0).withNano(0);
        catalog.scheduleShow(movie, screen, inThreeDays, prices);

        // ---------- wiring ----------
        PaymentService payments = new PaymentService(new PaymentStrategyFactory(List.of(
                new UpiPayment(),
                // Debit card: the bank declines.
                new DebitCardPayment() {
                    /**
                     * What: pretend the bank always says no.
                     * Why:  to try the "payment failed" scenario.
                     */
                    @Override
                    protected PaymentStatus outcome() {
                        return PaymentStatus.FAILED;
                    }
                },
                // Credit card: money is taken, but we never receive the answer.
                new CreditCardPayment() {
                    /**
                     * What: charge successfully, then throw as if the network dropped.
                     * Why:  to try the "money taken but no answer" scenario.
                     */
                    @Override
                    public PaymentStatus pay(String paymentId, BigDecimal amount) {
                        super.pay(paymentId, amount);
                        throw new IllegalStateException("connection lost");
                    }
                })));
        BookingService bookings = new BookingService(
                new InMemorySeatLockProvider(clock),
                payments,
                new TimeBasedCancellationPolicy(),
                List.of(new NotificationService(List.of(new EmailChannel(), new SmsChannel()))),
                clock);

        User asha = new User("U1", "Asha", "asha@example.com", "9000000001");
        User ravi = new User("U2", "Ravi", "ravi@example.com", "9000000002");

        Show show = catalog.showsFor("BLR", movie.getMovieId()).get(0);

        step("1. Happy path: lock two seats, pay by UPI");
        Booking first = bookings.createBooking(asha, show, List.of("A1", "B1"));
        System.out.println("  held, status=" + first.getStatus() + " total=" + first.getTotalAmount());
        bookings.pay(first.getBookingId(), PaymentMethod.UPI);
        System.out.println("  status=" + first.getStatus());

        step("2. 50 users race for seat A2");
        System.out.println("  winners=" + race(bookings, show, "A2", 50));

        step("3. All or nothing: C1 is free, A1 is taken");
        try {
            bookings.createBooking(ravi, show, List.of("C1", "A1"));
        } catch (SeatUnavailableException exception) {
            System.out.println("  rejected, C1 is still " + bookings.seatMap(show).get("C1"));
        }

        step("4. Payment fails: seat is released");
        Booking declined = bookings.createBooking(ravi, show, List.of("C1"));
        bookings.pay(declined.getBookingId(), PaymentMethod.DEBIT_CARD);
        System.out.println("  status=" + declined.getStatus()
                + " C1=" + bookings.seatMap(show).get("C1"));

        step("5. User closes the app: lock expires after 5 minutes");
        Booking abandoned = bookings.createBooking(ravi, show, List.of("C2"));
        System.out.println("  C2=" + bookings.seatMap(show).get("C2"));
        clock.advance(Duration.ofMinutes(5));
        System.out.println("  5 minutes later C2=" + bookings.seatMap(show).get("C2"));
        bookings.expireStaleBookings();
        System.out.println("  booking status=" + abandoned.getStatus());

        step("6. Gateway succeeds but we never hear back: reconciliation confirms");
        Booking lost = bookings.createBooking(ravi, show, List.of("B2"));
        Payment unknown = bookings.pay(lost.getBookingId(), PaymentMethod.CREDIT_CARD);
        System.out.println("  payment=" + unknown.getStatus() + " booking=" + lost.getStatus());
        bookings.reconcilePayments();
        System.out.println("  payment=" + unknown.getStatus() + " booking=" + lost.getStatus());

        step("7. Same, but we find out after the lock expired: refund");
        Booking late = bookings.createBooking(ravi, show, List.of("C1"));
        Payment latePayment = bookings.pay(late.getBookingId(), PaymentMethod.CREDIT_CARD);
        clock.advance(Duration.ofMinutes(6));
        bookings.reconcilePayments();
        System.out.println("  payment=" + latePayment.getStatus() + " booking=" + late.getStatus());

        step("8. Cancel a confirmed booking");
        BigDecimal refund = bookings.cancel(asha.getUserId(), first.getBookingId());
        System.out.println("  status=" + first.getStatus() + " refund=" + refund
                + " A1=" + bookings.seatMap(show).get("A1"));

        step("9. Asha's booking history");
        bookings.history(asha.getUserId()).forEach(booking -> System.out.println(
                "  " + booking.getStatus() + " amount=" + booking.getTotalAmount()));
    }

    /**
     * What: many users try to book the same seat at the same instant. Returns how many won.
     * Why:  proves there is no double booking: the answer must be exactly 1.
     * The CountDownLatch is a starting gun: all threads wait, then run together.
     */
    private static int race(BookingService bookings, Show show, String seatId, int users)
            throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(users);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < users; i++) {
            User user = new User("R" + i, "Racer " + i, "r" + i + "@example.com", "0");
            results.add(pool.submit(() -> {
                start.await();
                try {
                    bookings.createBooking(user, show, List.of(seatId));
                    return true;
                } catch (SeatUnavailableException exception) {
                    return false;
                }
            }));
        }
        start.countDown();
        int winners = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) {
                winners++;
            }
        }
        pool.shutdown();
        return winners;
    }

    /**
     * What: prints a heading.
     * Why:  keeps the console output readable.
     */
    private static void step(String title) {
        System.out.println("\n" + title);
    }

    /** A clock we can move forward, so the demo does not sleep for 5 minutes. */
    private static final class DemoClock extends Clock {
        private volatile Instant now = Instant.now();

        /**
         * What: moves this pretend clock forward.
         * Why:  to "wait" 5 minutes instantly.
         */
        void advance(Duration duration) {
            now = now.plus(duration);
        }

        /**
         * What: returns the pretend current time.
         * Why:  this is what the services read when they ask for "now".
         */
        @Override
        public Instant instant() {
            return now;
        }

        /**
         * What: returns the computer's time zone.
         * Why:  Java requires every Clock to provide it. LocalDateTime.now(clock) uses it.
         */
        @Override
        public ZoneId getZone() {
            return ZoneId.systemDefault();
        }

        /**
         * What: returns the same clock, ignoring the zone asked for.
         * Why:  Java requires the method. The demo never needs another zone.
         */
        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
