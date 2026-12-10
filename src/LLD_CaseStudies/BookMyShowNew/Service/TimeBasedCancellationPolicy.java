package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.models.Booking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * In simple words: the earlier you cancel, the more you get back.
 * Assumed rules: 24h or more before the show = 100%, 2h or more = 50%,
 * later = not allowed.
 */
public class TimeBasedCancellationPolicy implements CancellationPolicy {

    /**
     * What: measures the time left until the show and applies the rules above.
     * Why:  a late cancellation leaves the theatre with a seat it may not resell.
     */
    @Override
    public BigDecimal refundFor(Booking booking, LocalDateTime now) {
        Duration untilShow = Duration.between(now, booking.getShow().getStartTime());
        if (untilShow.compareTo(Duration.ofHours(24)) >= 0) {
            return booking.getTotalAmount();
        }
        if (untilShow.compareTo(Duration.ofHours(2)) >= 0) {
            return booking.getTotalAmount().divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
        }
        throw new IllegalStateException("Cancellation closes 2 hours before the show");
    }
}
