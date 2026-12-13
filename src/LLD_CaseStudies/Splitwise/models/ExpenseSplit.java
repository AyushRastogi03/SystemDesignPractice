package LLD_CaseStudies.Splitwise.models;

/** One participant's share of an expense. Amounts are in paise (1 rupee = 100) so we never use floating point for money. */
public class ExpenseSplit {
    private final User user;
    private final long amount;

    public ExpenseSplit(User user, long amount) {
        this.user = user;
        this.amount = amount;
    }

    public User getUser() { return user; }
    public long getAmount() { return amount; }
}
