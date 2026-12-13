package LLD_CaseStudies.Splitwise.models;

import LLD_CaseStudies.Splitwise.Enums.SplitType;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/** A bill that one person paid and several people share. Immutable once created. */
public class Expense {
    private final String id;
    private final String description;
    private final long totalAmount;
    private final User paidBy;
    private final List<ExpenseSplit> splits;
    private final SplitType splitType;
    private final String groupId; // null = expense between friends, not in a group
    private final LocalDateTime createdAt = LocalDateTime.now();

    public Expense(String id, String description, long totalAmount, User paidBy,
                   List<ExpenseSplit> splits, SplitType splitType, String groupId) {
        this.id = id;
        this.description = description;
        this.totalAmount = totalAmount;
        this.paidBy = paidBy;
        this.splits = Collections.unmodifiableList(splits);
        this.splitType = splitType;
        this.groupId = groupId;
    }

    public String getId() { return id; }
    public String getDescription() { return description; }
    public long getTotalAmount() { return totalAmount; }
    public User getPaidBy() { return paidBy; }
    public List<ExpenseSplit> getSplits() { return splits; }
    public SplitType getSplitType() { return splitType; }
    public String getGroupId() { return groupId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
