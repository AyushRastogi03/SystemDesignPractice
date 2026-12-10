package LLD_CaseStudies.BookMyShowNew.Enums;

/**
 * State of the money: PENDING = no answer yet, SUCCESS = received, FAILED = declined,
 * REFUND_PENDING = we owe it back, REFUNDED = returned.
 */
public enum PaymentStatus {
    PENDING, SUCCESS, FAILED, REFUND_PENDING, REFUNDED
}
