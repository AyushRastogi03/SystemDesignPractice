package LLD_CaseStudies.BookMyShowNew.models;

import LLD_CaseStudies.BookMyShowNew.Enums.SeatCategory;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * In simple words: one screening, e.g. "Interstellar, Screen 1, 6 PM".
 * Every show gets its own seating chart (showSeats).
 */
@Getter
public class Show {
    private final String showId;
    private final Movie movie;
    private final Screen screen;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    /** Keyed by physical seatId. */
    private final Map<String, ShowSeat> showSeats;

    /**
     * What: creates a show and prepares its seating chart.
     * Why:  when a show is announced, every chair must start as "free" for that show,
     *       with a price. Without this there is nothing for users to book.
     * Steps:
     *   1. End time = start time + movie length.
     *   2. For every physical seat in the screen, make one ShowSeat.
     *   3. Price it by category (Silver, Gold, Platinum). A missing price is an error.
     */
    public Show(String showId, Movie movie, Screen screen, LocalDateTime startTime,
                Map<SeatCategory, BigDecimal> prices) {
        this.showId = showId;
        this.movie = movie;
        this.screen = screen;
        this.startTime = startTime;
        this.endTime = startTime.plus(movie.getDuration());

        Map<String, ShowSeat> seats = new LinkedHashMap<>();
        for (Seat seat : screen.getSeats()) {
            BigDecimal price = prices.get(seat.getCategory());
            if (price == null) {
                throw new IllegalArgumentException("No price for " + seat.getCategory());
            }
            seats.put(seat.getSeatId(),
                    new ShowSeat(showId + "-" + seat.getSeatId(), seat, price));
        }
        this.showSeats = Map.copyOf(seats);
    }
}
