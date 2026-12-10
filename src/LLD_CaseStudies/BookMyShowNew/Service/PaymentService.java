package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.PaymentMethod;
import LLD_CaseStudies.BookMyShowNew.Enums.PaymentStatus;
import LLD_CaseStudies.BookMyShowNew.models.Payment;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In simple words: the cashier. Keeps all receipts and talks to the bank.
 * It knows nothing about seats.
 */
public class PaymentService {
    private final Map<String, Payment> payments = new ConcurrentHashMap<>();
    private final PaymentStrategyFactory factory;

    /**
     * What: receives the factory that knows how to handle each payment method.
     * Why:  the cashier does not need to know how UPI or cards work inside.
     */
    public PaymentService(PaymentStrategyFactory factory) {
        this.factory = factory;
    }

    /**
     * What: writes a new receipt marked PENDING.
     * Why:  recorded BEFORE the gateway is called, so a crash still leaves a trace.
     *       An unsupported payment method is rejected before anything is saved.
     */
    public Payment create(String bookingId, BigDecimal amount, PaymentMethod method) {
        factory.get(method);
        Payment payment = new Payment(UUID.randomUUID().toString(), bookingId, amount, method);
        payments.put(payment.getPaymentId(), payment);
        return payment;
    }

    /**
     * What: asks the bank to take the money.
     * Why:  if the call errors out we do NOT know whether money moved, so we answer
     *       PENDING, not FAILED. A timeout is not a failure.
     */
    public PaymentStatus charge(Payment payment) {
        try {
            return factory.get(payment.getMethod()).pay(payment.getPaymentId(), payment.getAmount());
        } catch (RuntimeException unknownOutcome) {
            return PaymentStatus.PENDING;
        }
    }

    /**
     * What: asks the bank "what happened to payment X?"
     * Why:  used when we never received the answer the first time.
     */
    public PaymentStatus queryGateway(Payment payment) {
        try {
            return factory.get(payment.getMethod()).checkStatus(payment.getPaymentId());
        } catch (RuntimeException unknownOutcome) {
            return PaymentStatus.PENDING;
        }
    }

    /**
     * What: sends money back, only if a refund is owed (REFUND_PENDING).
     * Why:  if it fails, the status stays REFUND_PENDING and is retried later, so no
     *       refund is forgotten.
     */
    public void processRefund(Payment payment) {
        if (payment.getStatus() != PaymentStatus.REFUND_PENDING) {
            return;
        }
        try {
            if (factory.get(payment.getMethod())
                    .refund(payment.getPaymentId(), payment.getRefundAmount())) {
                payment.markRefunded();
            }
        } catch (RuntimeException retryLater) {
            System.err.println("Refund will be retried for " + payment.getPaymentId());
        }
    }

    /**
     * What: finds a receipt by its id.
     * Why:  the bank's callback only tells us the payment id.
     */
    public Payment get(String paymentId) {
        Payment payment = payments.get(paymentId);
        if (payment == null) {
            throw new IllegalArgumentException("Unknown payment " + paymentId);
        }
        return payment;
    }

    /**
     * What: all receipts of one order.
     * Why:  to block a second payment while one is running, and to find what to refund.
     */
    public List<Payment> findByBooking(String bookingId) {
        return payments.values().stream()
                .filter(payment -> payment.getBookingId().equals(bookingId))
                .collect(Collectors.toList());
    }

    /**
     * What: all receipts in a given state.
     * Why:  the cleanup job needs every unanswered payment and every unsent refund.
     */
    public List<Payment> findByStatus(PaymentStatus status) {
        return payments.values().stream()
                .filter(payment -> payment.getStatus() == status)
                .collect(Collectors.toList());
    }
}
