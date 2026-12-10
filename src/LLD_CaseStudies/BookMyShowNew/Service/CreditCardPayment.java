package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.PaymentMethod;

/**
 * In simple words: paying by credit card. Behaves like the pretend bank for now.
 */
public class CreditCardPayment extends SimulatedPayment {
    /**
     * What: says "I handle credit card payments".
     * Why:  so the factory can pick this class when the user chooses it.
     */
    @Override
    public PaymentMethod method() {
        return PaymentMethod.CREDIT_CARD;
    }
}
