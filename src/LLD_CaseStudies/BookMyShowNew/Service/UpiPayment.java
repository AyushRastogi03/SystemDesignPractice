package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.PaymentMethod;

/**
 * In simple words: paying by UPI. Behaves like the pretend bank for now.
 */
public class UpiPayment extends SimulatedPayment {
    /**
     * What: says "I handle UPI payments".
     * Why:  so the factory can pick this class when the user chooses it.
     */
    @Override
    public PaymentMethod method() {
        return PaymentMethod.UPI;
    }
}
