package LLD_CaseStudies.Splitwise.models;

/** One line of "who owes whom": fromUser owes toUser this amount. Always positive. */
public class Balance {
    private final User fromUser;
    private final User toUser;
    private final long amount;

    public Balance(User fromUser, User toUser, long amount) {
        this.fromUser = fromUser;
        this.toUser = toUser;
        this.amount = amount;
    }

    public User getFromUser() { return fromUser; }
    public User getToUser() { return toUser; }
    public long getAmount() { return amount; }
}
