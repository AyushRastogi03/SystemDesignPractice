package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.models.Booking;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * In simple words: the rule book for refunds.
 * Strategy pattern: refund rules can differ per theatre or offer.
 */
public interface CancellationPolicy {

    /**
     * What: how much money to return if cancelled now.
     * Why:  returns the refund amount, or throws IllegalStateException if cancelling
     *       is not allowed.
     */
    BigDecimal refundFor(Booking booking, LocalDateTime now);
}
