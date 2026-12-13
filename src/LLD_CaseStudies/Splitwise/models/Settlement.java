package LLD_CaseStudies.Splitwise.models;

import LLD_CaseStudies.Splitwise.Enums.SettlementStatus;

import java.time.LocalDateTime;

/** "paidBy handed paidTo some money". A separate record from Expense: expenses are never edited when someone pays back. */
public class Settlement {
    private final String id;
    private final User paidBy;
    private final User paidTo;
    private final long amount;
    private final String groupId; // null = settled outside any group
    private final SettlementStatus status;
    private final LocalDateTime createdAt = LocalDateTime.now();

    public Settlement(String id, User paidBy, User paidTo, long amount, String groupId, SettlementStatus status) {
        this.id = id;
        this.paidBy = paidBy;
        this.paidTo = paidTo;
        this.amount = amount;
        this.groupId = groupId;
        this.status = status;
    }

    public String getId() { return id; }
    public User getPaidBy() { return paidBy; }
    public User getPaidTo() { return paidTo; }
    public long getAmount() { return amount; }
    public String getGroupId() { return groupId; }
    public SettlementStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
