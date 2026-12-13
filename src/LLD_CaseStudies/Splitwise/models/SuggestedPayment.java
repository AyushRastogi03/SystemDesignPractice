package LLD_CaseStudies.Splitwise.models;

/** "from pays to the amount". Used for simplified debts and for recorded settle-ups. */
public class SuggestedPayment {
    private final User from;
    private final User to;
    private final long amount;

    public SuggestedPayment(User from, User to, long amount) {
        this.from = from;
        this.to = to;
        this.amount = amount;
    }

    public User getFrom() { return from; }
    public User getTo() { return to; }
    public long getAmount() { return amount; }
}
