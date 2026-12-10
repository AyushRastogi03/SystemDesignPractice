package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.PaymentMethod;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * In simple words: a front desk that sends you to the right payment counter.
 * Factory pattern: a new payment method is registered here, with no change to the
 * booking flow.
 */
public class PaymentStrategyFactory {
    private final Map<PaymentMethod, PaymentStrategy> strategies = new EnumMap<>(PaymentMethod.class);

    /**
     * What: files every payment class under its method name.
     * Why:  done once at start, so choosing later is a simple lookup.
     */
    public PaymentStrategyFactory(List<PaymentStrategy> available) {
        available.forEach(strategy -> strategies.put(strategy.method(), strategy));
    }

    /**
     * What: returns the class that handles the chosen method.
     * Why:  avoids if/else chains in the booking code. Unknown methods are an error.
     */
    public PaymentStrategy get(PaymentMethod method) {
        PaymentStrategy strategy = strategies.get(method);
        if (strategy == null) {
            throw new IllegalArgumentException("Unsupported payment method: " + method);
        }
        return strategy;
    }
}
