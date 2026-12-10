package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.PaymentStatus;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In simple words: a pretend bank, because this project has no real one.
 * It remembers each paymentId so a retry never charges twice.
 */
public abstract class SimulatedPayment implements PaymentStrategy {
    private final Map<String, PaymentStatus> ledger = new ConcurrentHashMap<>();

    /**
     * What: "charges" the user and remembers the result under the paymentId.
     * Why:  asking again with the same id returns the earlier result, no new charge.
     */
    @Override
    public PaymentStatus pay(String paymentId, BigDecimal amount) {
        return ledger.computeIfAbsent(paymentId, id -> outcome());
    }

    /**
     * What: returns the remembered result, or PENDING if it has never seen the id.
     * Why:  lets the demo show recovery of a lost answer.
     */
    @Override
    public PaymentStatus checkStatus(String paymentId) {
        return ledger.getOrDefault(paymentId, PaymentStatus.PENDING);
    }

    /**
     * What: always says the refund worked.
     * Why:  it is a pretend bank. A real one would call the bank's refund service.
     */
    @Override
    public boolean refund(String paymentId, BigDecimal amount) {
        return true;
    }

    /**
     * What: decides whether a charge succeeds. Default is SUCCESS.
     * Why:  the demo overrides it to pretend a card was declined.
     */
    protected PaymentStatus outcome() {
        return PaymentStatus.SUCCESS;
    }
}
