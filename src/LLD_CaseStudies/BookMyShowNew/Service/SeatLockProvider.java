package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.ShowSeatStatus;
import LLD_CaseStudies.BookMyShowNew.models.Show;
import LLD_CaseStudies.BookMyShowNew.models.ShowSeat;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * In simple words: the keeper of the seating chart. Anyone who wants to hold, sell
 * or free a seat must ask the keeper, and the keeper serves one request at a time.
 *
 * The only place that changes seat state. Each method is atomic.
 * Swap the implementation for a database or Redis one to run several instances.
 */
public interface SeatLockProvider {

    /**
     * What: hold these seats for this booking until the given time.
     * Why:  so that nobody else can buy them while the user is paying.
     * All or nothing: locks every seat, or none of them.
     */
    boolean tryLock(Show show, List<ShowSeat> seats, String bookingId, Instant expiresAt);

    /**
     * What: turn the temporary hold into a sale (LOCKED -> BOOKED).
     * Why:  the user has paid. It succeeds only if this booking still holds an
     *       unexpired lock on every seat.
     */
    boolean confirm(Show show, List<ShowSeat> seats, String bookingId);

    /**
     * What: give the seats back.
     * Why:  after failure, expiry or cancellation. Frees only the seats this booking
     *       still owns.
     */
    void release(Show show, List<ShowSeat> seats, String bookingId);

    /**
     * What: the current seating chart, keyed by physical seatId.
     * Why:  the user must see which seats are free before choosing.
     */
    Map<String, ShowSeatStatus> seatMap(Show show);
}
