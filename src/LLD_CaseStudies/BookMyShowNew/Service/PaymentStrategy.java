package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.PaymentMethod;
import LLD_CaseStudies.BookMyShowNew.Enums.PaymentStatus;

import java.math.BigDecimal;

/**
 * In simple words: the common "plug shape" for every way of paying. UPI and cards
 * work differently inside but are used in exactly the same way.
 *
 * Strategy pattern: one implementation per payment method.
 * paymentId is the idempotency key.
 */
public interface PaymentStrategy {

    /**
     * What: says which payment method this class handles.
     * Why:  the factory uses it to file each class under the right name.
     */
    PaymentMethod method();

    /**
     * What: takes the money.
     * Why:  returns SUCCESS, FAILED, or PENDING when the outcome is not known yet.
     */
    PaymentStatus pay(String paymentId, BigDecimal amount);

    /**
     * What: looks up an earlier payment.
     * Why:  used by reconciliation when we never heard back from pay().
     */
    PaymentStatus checkStatus(String paymentId);

    /**
     * What: gives money back. Returns true if the bank accepted it.
     * Why:  needed for cancellations and for payments that arrived too late.
     *       Must be safe to call twice for the same paymentId.
     */
    boolean refund(String paymentId, BigDecimal amount);
}
