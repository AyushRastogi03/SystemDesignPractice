package LLD_CaseStudies.BookMyShowNew.models;

import LLD_CaseStudies.BookMyShowNew.Enums.ShowSeatStatus;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * In simple words: one box on the seating chart of one show.
 * "Is chair A1 free for the 6 PM show, and what does it cost?"
 *
 * A lock is like a "reserved for 5 minutes" sticky note on that box.
 *
 * Not thread safe on its own: only SeatLockProvider may call the state methods,
 * and it does so while holding the show's lock.
 */
public class ShowSeat {
    @Getter
    private final String showSeatId;
    @Getter
    private final Seat seat;
    @Getter
    private final BigDecimal price;

    private ShowSeatStatus status = ShowSeatStatus.AVAILABLE;
    /** Booking that holds or owns this seat; null when available. */
    private String bookingId;
    private Instant lockExpiresAt;

    /**
     * What: creates the box for one chair in one show. It starts as AVAILABLE.
     * Why:  each show needs its own copy of availability and price.
     */
    public ShowSeat(String showSeatId, Seat seat, BigDecimal price) {
        this.showSeatId = showSeatId;
        this.seat = seat;
        this.price = price;
    }

    /**
     * What: tells whether the seat is AVAILABLE, LOCKED or BOOKED at the given time.
     * Why:  a user may close the app and never pay. Their sticky note is still on the
     *       seat, but if its 5 minutes are over we ignore it and call the seat free.
     *       So nobody has to remove the note for the system to behave correctly.
     */
    public ShowSeatStatus statusAt(Instant now) {
        if (status == ShowSeatStatus.LOCKED && !now.isBefore(lockExpiresAt)) {
            return ShowSeatStatus.AVAILABLE;
        }
        return status;
    }

    /**
     * What: "Is this seat still held by THIS booking, with time left?"
     * Why:  checked just before confirming. If your 5 minutes ran out, you must not
     *       get the seat, even if you have paid.
     */
    public boolean isLockedBy(String bookingId, Instant now) {
        return statusAt(now) == ShowSeatStatus.LOCKED && bookingId.equals(this.bookingId);
    }

    /**
     * What: "Does this seat currently belong to this booking?"
     * Why:  checked before freeing a seat. If your hold expired and someone else took
     *       the seat, your late failure or cancel must not free THEIR seat.
     */
    public boolean isOwnedBy(String bookingId) {
        return bookingId.equals(this.bookingId);
    }

    /**
     * What: puts the "reserved" note on the seat: who holds it and until when.
     * Why:  stops others from taking the seat while this user is paying.
     */
    public void lock(String bookingId, Instant expiresAt) {
        this.status = ShowSeatStatus.LOCKED;
        this.bookingId = bookingId;
        this.lockExpiresAt = expiresAt;
    }

    /**
     * What: makes the hold permanent (BOOKED) and removes the timer.
     * Why:  the user has paid, so the seat must never expire now.
     *       bookingId stays, so we still know who owns it.
     */
    public void book() {
        this.status = ShowSeatStatus.BOOKED;
        this.lockExpiresAt = null;
    }

    /**
     * What: wipes the note and makes the seat AVAILABLE again.
     * Why:  payment failed, time ran out or the booking was cancelled, so someone
     *       else should be able to buy it.
     */
    public void release() {
        this.status = ShowSeatStatus.AVAILABLE;
        this.bookingId = null;
        this.lockExpiresAt = null;
    }
}
