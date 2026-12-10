package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.BookingEvent;
import LLD_CaseStudies.BookMyShowNew.Enums.BookingStatus;
import LLD_CaseStudies.BookMyShowNew.Enums.PaymentMethod;
import LLD_CaseStudies.BookMyShowNew.Enums.PaymentStatus;
import LLD_CaseStudies.BookMyShowNew.Enums.ShowSeatStatus;
import LLD_CaseStudies.BookMyShowNew.models.Booking;
import LLD_CaseStudies.BookMyShowNew.models.Payment;
import LLD_CaseStudies.BookMyShowNew.models.Show;
import LLD_CaseStudies.BookMyShowNew.models.ShowSeat;
import LLD_CaseStudies.BookMyShowNew.models.User;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In simple words: the clerk at the ticket counter. Takes the order, asks the
 * seat keeper to hold seats, asks the cashier (PaymentService) to collect money,
 * then issues or cancels the ticket and informs the customer.
 *
 * Locking rules:
 *  - confirm, fail, expire and cancel of one booking run inside synchronized(booking);
 *  - lock order is always booking -> show (inside SeatLockProvider), never the reverse;
 *  - no gateway call or notification happens while a lock is held.
 */
public class BookingService {
    public static final Duration LOCK_DURATION = Duration.ofMinutes(5);

    private final Map<String, Booking> bookings = new ConcurrentHashMap<>();
    private final SeatLockProvider seatLockProvider;
    private final PaymentService paymentService;
    private final CancellationPolicy cancellationPolicy;
    private final List<BookingObserver> observers;
    private final Clock clock;

    /**
     * What: receives the helpers the clerk works with.
     * Why:  they are passed in instead of created here, so any of them can be swapped
     *       (another seat store, another refund rule, a test clock) without changing
     *       this class.
     */
    public BookingService(SeatLockProvider seatLockProvider, PaymentService paymentService,
                          CancellationPolicy cancellationPolicy, List<BookingObserver> observers,
                          Clock clock) {
        this.seatLockProvider = seatLockProvider;
        this.paymentService = paymentService;
        this.cancellationPolicy = cancellationPolicy;
        this.observers = List.copyOf(observers);
        this.clock = clock;
    }

    /**
     * STEP 1 OF BUYING A TICKET: "I want these seats."
     *
     * What: checks the request, holds the seats for 5 minutes, creates a PENDING order.
     * Why:  the user needs time to pay without someone else taking the seats.
     * Fails if: no seats or duplicates, show already started, unknown seat, or any
     *       seat is already held or sold.
     */
    public Booking createBooking(User user, Show show, List<String> seatIds) {
        // Basic checks first, so that bad requests never touch the seats.
        if (seatIds == null || seatIds.isEmpty()
                || new HashSet<>(seatIds).size() != seatIds.size()) {
            throw new IllegalArgumentException("Select at least one seat, without duplicates");
        }
        if (!LocalDateTime.now(clock).isBefore(show.getStartTime())) {
            throw new IllegalStateException("Show has already started");
        }
        // Turn seat names ("A1") into this show's seat boxes.
        List<ShowSeat> seats = new ArrayList<>();
        for (String seatId : seatIds) {
            ShowSeat seat = show.getShowSeats().get(seatId);
            if (seat == null) {
                throw new IllegalArgumentException("No seat " + seatId + " in this show");
            }
            seats.add(seat);
        }

        // The hold ends 5 minutes from now.
        Instant now = clock.instant();
        Booking booking = new Booking(UUID.randomUUID().toString(), user, show, seats,
                now, now.plus(LOCK_DURATION));
        // The important step: reserve the seats. If someone was faster, stop here.
        if (!seatLockProvider.tryLock(show, seats, booking.getBookingId(), booking.getExpiresAt())) {
            throw new SeatUnavailableException("One or more seats are not available: " + seatIds);
        }
        // Remember the order only after the seats are really ours.
        bookings.put(booking.getBookingId(), booking);
        return booking;
    }

    /**
     * STEP 2: "Here is my money."
     *
     * What: records a payment attempt, asks the bank to charge, then applies the answer.
     * Why:  money must be collected before the ticket is confirmed.
     * Note: synchronized(booking) stops a double click from charging twice. The bank
     *       is called outside it, because the bank may be slow.
     */
    public Payment pay(String bookingId, PaymentMethod method) {
        Booking booking = getBooking(bookingId);
        Payment payment;
        // One thread at a time per order.
        synchronized (booking) {
            expireIfDue(booking);
            if (booking.getStatus() != BookingStatus.PENDING) {
                throw new IllegalStateException("Cannot pay, booking is " + booking.getStatus());
            }
            boolean inProgress = paymentService.findByBooking(bookingId).stream()
                    .anyMatch(existing -> existing.getStatus() == PaymentStatus.PENDING);
            if (inProgress) {
                throw new IllegalStateException("A payment is already in progress");
            }
            payment = paymentService.create(bookingId, booking.getTotalAmount(), method);
        }
        // Talk to the bank, then act on its answer.
        handlePaymentResult(payment.getPaymentId(), paymentService.charge(payment));
        return payment;
    }

    /**
     * STEP 3: the bank has answered. What do we do with the order?
     *
     * What:
     *   SUCCESS and seats still ours -> sell the seats, CONFIRM the booking.
     *   SUCCESS but seats lost       -> give the money back.
     *   FAILED                       -> free the seats, mark the booking FAILED.
     *   no answer yet (PENDING)      -> do nothing, check again later.
     * Why:  this is the one place where money and seats are matched, so they can
     *       never disagree.
     * Called by pay(), by the bank's callback (webhook) and by reconcilePayments(), so
     * it may run twice for the same payment. The second run must do nothing.
     */
    public void handlePaymentResult(String paymentId, PaymentStatus result) {
        // Not a final answer yet, so there is nothing to do.
        if (result != PaymentStatus.SUCCESS && result != PaymentStatus.FAILED) {
            return;
        }
        Payment payment = paymentService.get(paymentId);
        Booking booking = getBooking(payment.getBookingId());
        BookingEvent event = null;
        synchronized (booking) {
            // The bank first said "failed" and now says "success": the money did move.
            boolean lateSuccess = payment.getStatus() == PaymentStatus.FAILED
                    && result == PaymentStatus.SUCCESS;
            if (payment.getStatus() != PaymentStatus.PENDING && !lateSuccess) {
                return; // already handled
            }
            // Case 1: the bank declined.
            if (result == PaymentStatus.FAILED) {
                payment.markFailed();
                if (booking.getStatus() == BookingStatus.PENDING) {
                    releaseSeats(booking);
                    booking.fail();
                    event = BookingEvent.PAYMENT_FAILED;
                }
            } else {
                // Case 2: we got the money.
                payment.markSuccess();
                if (booking.getStatus() == BookingStatus.PENDING
                        && seatLockProvider.confirm(booking.getShow(), booking.getSeats(),
                        booking.getBookingId())) {
                    booking.confirm();
                    event = BookingEvent.CONFIRMED;
                } else {
                    // Money was taken but the seats can no longer be given: refund.
                    if (booking.getStatus() == BookingStatus.PENDING) {
                        releaseSeats(booking);
                        booking.expire();
                    }
                    payment.markRefundPending(payment.getAmount());
                    event = BookingEvent.EXPIRED_AFTER_PAYMENT;
                }
            }
        }
        // Done outside the lock. Does nothing unless a refund is owed.
        paymentService.processRefund(payment);
        publish(event, booking);
    }

    /**
     * What: cancels a confirmed ticket and returns the amount refunded.
     * Why:  users change plans. The rules decide how much money comes back.
     * Fails if: not your booking, not CONFIRMED, or it is too close to show time.
     */
    public BigDecimal cancel(String userId, String bookingId) {
        Booking booking = getBooking(bookingId);
        if (!booking.getUser().getUserId().equals(userId)) {
            throw new IllegalArgumentException("Booking does not belong to this user");
        }
        Payment payment;
        BigDecimal refund;
        synchronized (booking) {
            if (booking.getStatus() != BookingStatus.CONFIRMED) {
                throw new IllegalStateException("Only a confirmed booking can be cancelled");
            }
            // Ask the rule book how much to return. It throws if not allowed.
            refund = cancellationPolicy.refundFor(booking, LocalDateTime.now(clock));
            payment = paymentService.findByBooking(bookingId).stream()
                    .filter(existing -> existing.getStatus() == PaymentStatus.SUCCESS)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No successful payment found"));
            // Write down the cancellation and the money owed before calling the bank.
            booking.cancel();
            releaseSeats(booking);
            payment.markRefundPending(refund);
        }
        paymentService.processRefund(payment);
        publish(BookingEvent.CANCELLED, booking);
        return refund;
    }

    /**
     * What: goes through all unpaid orders and closes the ones older than 5 minutes.
     * Why:  tidying up, so history shows EXPIRED and not "pending" forever. The seats
     *       already count as free without this (see ShowSeat.statusAt).
     */
    public void expireStaleBookings() {
        for (Booking booking : bookings.values()) {
            synchronized (booking) {
                expireIfDue(booking);
            }
        }
    }

    /**
     * What: for payments with no answer, asks the bank what happened. Also retries
     *       refunds that did not go through.
     * Why:  the network can drop or the app can restart after the bank took the money.
     *       Like an accountant matching our records with the bank's.
     */
    public void reconcilePayments() {
        for (Payment payment : paymentService.findByStatus(PaymentStatus.PENDING)) {
            handlePaymentResult(payment.getPaymentId(), paymentService.queryGateway(payment));
        }
        paymentService.findByStatus(PaymentStatus.REFUND_PENDING)
                .forEach(paymentService::processRefund);
    }

    /**
     * What: returns which seats of a show are free, held or sold.
     * Why:  for the seat selection screen. It just asks the seat keeper.
     */
    public Map<String, ShowSeatStatus> seatMap(Show show) {
        return seatLockProvider.seatMap(show);
    }

    /**
     * What: finds an order by its id.
     * Why:  pay, cancel and payment results only carry an id. An unknown id is an error.
     */
    public Booking getBooking(String bookingId) {
        Booking booking = bookings.get(bookingId);
        if (booking == null) {
            throw new IllegalArgumentException("Unknown booking " + bookingId);
        }
        return booking;
    }

    /**
     * What: all orders of one user, newest first.
     * Why:  the "My bookings" screen.
     */
    public List<Booking> history(String userId) {
        return bookings.values().stream()
                .filter(booking -> booking.getUser().getUserId().equals(userId))
                .sorted(Comparator.comparing(Booking::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    /**
     * What: if this order is unpaid and its time is over, free its seats and mark it EXPIRED.
     * Why:  used by both pay() and the cleanup job, so the rule is written only once.
     *       Callers already hold synchronized(booking).
     */
    private void expireIfDue(Booking booking) {
        if (booking.getStatus() == BookingStatus.PENDING
                && !clock.instant().isBefore(booking.getExpiresAt())) {
            releaseSeats(booking);
            booking.expire();
        }
    }

    /**
     * What: frees all seats of one order.
     * Why:  a short helper, because failure, expiry and cancellation all need it.
     */
    private void releaseSeats(Booking booking) {
        seatLockProvider.release(booking.getShow(), booking.getSeats(), booking.getBookingId());
    }

    /**
     * What: tells every listener that something happened (confirmed, failed, cancelled).
     * Why:  the booking code should not care who is listening (email, SMS, later
     *       WhatsApp). If sending a message fails, the booking is still valid.
     */
    private void publish(BookingEvent event, Booking booking) {
        if (event == null) {
            return;
        }
        for (BookingObserver observer : observers) {
            try {
                observer.onEvent(event, booking);
            } catch (RuntimeException exception) {
                System.err.println("Observer failed: " + exception.getMessage());
            }
        }
    }
}
