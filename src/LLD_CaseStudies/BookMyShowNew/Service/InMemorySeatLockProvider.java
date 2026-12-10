package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.ShowSeatStatus;
import LLD_CaseStudies.BookMyShowNew.models.Show;
import LLD_CaseStudies.BookMyShowNew.models.ShowSeat;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In simple words: each show has one key to its seating chart. Whoever has the key
 * can read and change the chart. Everyone else waits for a moment.
 *
 * One monitor per show. Different shows never block each other, multi seat
 * requests are all or nothing, and with a single lock there is no deadlock.
 * Works inside one JVM only.
 */
public class InMemorySeatLockProvider implements SeatLockProvider {
    private final Map<String, Object> showLocks = new ConcurrentHashMap<>();
    private final Clock clock;

    /**
     * What: receives the clock used to check lock expiry.
     * Why:  passing the clock in lets the demo jump 5 minutes ahead without waiting.
     */
    public InMemorySeatLockProvider(Clock clock) {
        this.clock = clock;
    }

    /**
     * What: hold all the requested seats, or none.
     * Why:  two people must never get the same seat.
     *
     * Everyday picture: you ask the counter for A1 and A2. The clerk first looks at
     * both. Only if both are free does the clerk put "reserved" on them. While the
     * clerk is doing this, nobody else can touch this show's chart.
     */
    @Override
    public boolean tryLock(Show show, List<ShowSeat> seats, String bookingId, Instant expiresAt) {
        // Take this show's key. Other threads for the same show wait here.
        synchronized (lockFor(show)) {
            Instant now = clock.instant();
            // Check every seat first, then write: both inside the same critical section.
            for (ShowSeat seat : seats) {
                if (seat.statusAt(now) != ShowSeatStatus.AVAILABLE) {
                    return false;
                }
            }
            // All were free, so reserve them. No one could change them in between.
            seats.forEach(seat -> seat.lock(bookingId, expiresAt));
            return true;
        }
    }

    /**
     * What: mark the held seats as sold.
     * Why:  payment succeeded. But first make sure the hold is still ours: if the
     *       5 minutes ran out, someone else may already have the seat.
     * Returns false without changing anything if even one seat is no longer ours.
     */
    @Override
    public boolean confirm(Show show, List<ShowSeat> seats, String bookingId) {
        synchronized (lockFor(show)) {
            Instant now = clock.instant();
            for (ShowSeat seat : seats) {
                if (!seat.isLockedBy(bookingId, now)) {
                    return false;
                }
            }
            seats.forEach(ShowSeat::book);
            return true;
        }
    }

    /**
     * What: free the seats that this booking owns.
     * Why:  so others can buy them. Seats now owned by another booking are skipped.
     */
    @Override
    public void release(Show show, List<ShowSeat> seats, String bookingId) {
        synchronized (lockFor(show)) {
            seats.stream()
                    .filter(seat -> seat.isOwnedBy(bookingId))
                    .forEach(ShowSeat::release);
        }
    }

    /**
     * What: takes a "photo" of the seating chart (seatId -> status).
     * Why:  the screen where the user picks seats. It is read while holding the key,
     *       so the photo is never half updated. It can be out of date a second later,
     *       which is fine because tryLock checks again.
     */
    @Override
    public Map<String, ShowSeatStatus> seatMap(Show show) {
        synchronized (lockFor(show)) {
            Instant now = clock.instant();
            Map<String, ShowSeatStatus> snapshot = new TreeMap<>();
            show.getShowSeats().forEach((seatId, seat) -> snapshot.put(seatId, seat.statusAt(now)));
            return snapshot;
        }
    }

    /**
     * What: returns the key (lock object) for a show, creating it the first time.
     * Why:  everyone booking the same show must wait on the SAME object. Different
     *       shows get different objects, so they do not slow each other down.
     */
    private Object lockFor(Show show) {
        return showLocks.computeIfAbsent(show.getShowId(), id -> new Object());
    }
}
