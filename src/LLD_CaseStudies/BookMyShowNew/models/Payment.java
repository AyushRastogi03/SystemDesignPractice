package LLD_CaseStudies.BookMyShowNew.models;

import LLD_CaseStudies.BookMyShowNew.Enums.PaymentMethod;
import LLD_CaseStudies.BookMyShowNew.Enums.PaymentStatus;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * In simple words: the money receipt for one attempt to pay.
 * paymentId is also the idempotency key sent to the gateway, meaning the bank can
 * recognise a repeated request and not charge twice.
 *
 * Lifecycle:  PENDING -> SUCCESS -> REFUND_PENDING -> REFUNDED
 *             PENDING -> FAILED  (-> SUCCESS if the gateway reports success late)
 */
@Getter
public class Payment {
    private final String paymentId;
    private final String bookingId;
    private final BigDecimal amount;
    private final PaymentMethod method;
    private volatile PaymentStatus status = PaymentStatus.PENDING;
    private volatile BigDecimal refundAmount = BigDecimal.ZERO;

    /**
     * What: creates the receipt in PENDING state.
     * Why:  it is saved BEFORE asking the bank, so even if something breaks we know
     *       that we asked and can check later.
     */
    public Payment(String paymentId, String bookingId, BigDecimal amount, PaymentMethod method) {
        this.paymentId = paymentId;
        this.bookingId = bookingId;
        this.amount = amount;
        this.method = method;
    }

    /**
     * What: records that the money was received.
     * Why:  proof of payment. A confirmed booking must have this.
     * Note: no checks here. BookingService checks the current status before calling.
     */
    public void markSuccess() {
        status = PaymentStatus.SUCCESS;
    }

    /**
     * What: records that the bank declined the payment.
     * Why:  so that we release the seats and do not treat it as paid.
     */
    public void markFailed() {
        status = PaymentStatus.FAILED;
    }

    /**
     * What: notes that we owe the user this amount, but have not sent it yet.
     * Why:  if the refund call fails or the app stops, the debt is still written down
     *       and can be retried. The amount may be partial (e.g. 50% on cancellation).
     */
    public void markRefundPending(BigDecimal refundAmount) {
        this.refundAmount = refundAmount;
        status = PaymentStatus.REFUND_PENDING;
    }

    /**
     * What: records that the money has gone back to the user.
     * Why:  so that we do not keep retrying the refund.
     */
    public void markRefunded() {
        status = PaymentStatus.REFUNDED;
    }
}
