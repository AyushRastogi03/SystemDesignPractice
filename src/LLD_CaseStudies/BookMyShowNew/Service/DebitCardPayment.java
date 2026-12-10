package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.PaymentMethod;

/**
 * In simple words: paying by debit card. Behaves like the pretend bank for now.
 */
public class DebitCardPayment extends SimulatedPayment {
    /**
     * What: says "I handle debit card payments".
     * Why:  so the factory can pick this class when the user chooses it.
     */
    @Override
    public PaymentMethod method() {
        return PaymentMethod.DEBIT_CARD;
    }
}
