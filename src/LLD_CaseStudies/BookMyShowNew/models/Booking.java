package LLD_CaseStudies.BookMyShowNew.models;

import LLD_CaseStudies.BookMyShowNew.Enums.BookingStatus;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * In simple words: the user's order slip: who, which show, which seats, how much,
 * and what stage it is at.
 *
 * References its seats, does not own them. Movie and screen are reached through
 * the show, so they are not stored again here.
 *
 * Lifecycle:  PENDING -> CONFIRMED -> CANCELLED
 *             PENDING -> FAILED      (payment failed)
 *             PENDING -> EXPIRED     (5 minute lock ran out)
 * Callers change state only while synchronized on the booking.
 */
@Getter
public class Booking {
    private final String bookingId;
    private final User user;
    private final Show show;
    private final List<ShowSeat> seats;
    private final BigDecimal totalAmount;
    private final Instant createdAt;
    private final Instant expiresAt;
    private volatile BookingStatus status = BookingStatus.PENDING;

    /**
     * What: creates a new order in PENDING state (not paid yet).
     * Why:  we need a record of the request before money is involved.
     * Checks:
     *   - at least one seat is chosen;
     *   - every seat belongs to this show (not to some other show).
     * The total is added up now and saved, so a later price change does not alter it.
     */
    public Booking(String bookingId, User user, Show show, List<ShowSeat> seats,
                   Instant createdAt, Instant expiresAt) {
        if (seats == null || seats.isEmpty()) {
            throw new IllegalArgumentException("A booking needs at least one seat");
        }
        if (!show.getShowSeats().values().containsAll(seats)) {
            throw new IllegalArgumentException("All seats must belong to the booked show");
        }
        this.bookingId = bookingId;
        this.user = user;
        this.show = show;
        this.seats = List.copyOf(seats);
        this.totalAmount = seats.stream()
                .map(ShowSeat::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    /**
     * What: PENDING -> CONFIRMED.
     * Why:  called when payment succeeded and the seats are secured. This is the ticket.
     */
    public void confirm() {
        move(BookingStatus.PENDING, BookingStatus.CONFIRMED);
    }

    /**
     * What: PENDING -> FAILED.
     * Why:  the payment was declined, so this order is closed.
     */
    public void fail() {
        move(BookingStatus.PENDING, BookingStatus.FAILED);
    }

    /**
     * What: PENDING -> EXPIRED.
     * Why:  the user did not finish paying within 5 minutes.
     */
    public void expire() {
        move(BookingStatus.PENDING, BookingStatus.EXPIRED);
    }

    /**
     * What: CONFIRMED -> CANCELLED.
     * Why:  the user returns a ticket they already paid for.
     */
    public void cancel() {
        move(BookingStatus.CONFIRMED, BookingStatus.CANCELLED);
    }

    /**
     * What: changes the status only if the current status is the expected one.
     * Why:  a safety gate. It blocks nonsense such as confirming twice, or cancelling
     *       an order that was never paid. All four methods above go through here.
     */
    private void move(BookingStatus from, BookingStatus to) {
        if (status != from) {
            throw new IllegalStateException("Booking " + bookingId + " cannot go "
                    + status + " -> " + to);
        }
        status = to;
    }
}
