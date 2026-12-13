package LLD_CaseStudies.Splitwise.Service;

import LLD_CaseStudies.Splitwise.Enums.SettlementStatus;
import LLD_CaseStudies.Splitwise.Enums.SplitType;
import LLD_CaseStudies.Splitwise.models.Balance;
import LLD_CaseStudies.Splitwise.models.Expense;
import LLD_CaseStudies.Splitwise.models.ExpenseSplit;
import LLD_CaseStudies.Splitwise.models.Group;
import LLD_CaseStudies.Splitwise.models.Settlement;
import LLD_CaseStudies.Splitwise.models.SuggestedPayment;
import LLD_CaseStudies.Splitwise.models.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Entry point (facade) of the system. Keeps users, groups, expenses, settlements and balances.
 *
 * Two kinds of records:
 *  - HISTORY (never edited): the list of Expenses and the list of Settlements.
 *  - BALANCES (updated on every event): one BalanceSheet overall + one per group.
 * Every public method that changes data is synchronized, so two people adding expenses at the same time
 * cannot corrupt the balances (version 1: one lock for everything; see the notes for finer locking).
 */
public class SplitwiseService {
    private final Map<String, User> users = new HashMap<>();
    private final Map<String, Group> groups = new HashMap<>();
    private final Map<String, BalanceSheet> groupSheets = new HashMap<>();
    private final BalanceSheet overallSheet = new BalanceSheet();
    private final List<Expense> expenses = new ArrayList<>();
    private final List<Settlement> settlements = new ArrayList<>();
    private final List<ExpenseObserver> observers = new ArrayList<>();

    private final SplitStrategyFactory strategyFactory = new SplitStrategyFactory();
    private final DebtSimplifier debtSimplifier = new DebtSimplifier();
    private final AtomicInteger expenseSeq = new AtomicInteger();
    private final AtomicInteger settlementSeq = new AtomicInteger();
    private final AtomicInteger groupSeq = new AtomicInteger();

    public void addObserver(ExpenseObserver observer) { observers.add(observer); }

    // ---------------- FR1, FR2, FR3: users and groups ----------------

    public synchronized User registerUser(String id, String name, String email) {
        User user = new User(id, name, email);
        users.put(id, user);
        return user;
    }

    public synchronized Group createGroup(String name, List<User> members) {
        Group group = new Group("G" + groupSeq.incrementAndGet(), name, members);
        groups.put(group.getId(), group);
        groupSheets.put(group.getId(), new BalanceSheet());
        return group;
    }

    public synchronized void addMember(String groupId, User user) {
        requireGroup(groupId).addMember(user);
    }

    /** A member can leave only after they have settled up inside the group; otherwise their debts would be orphaned. */
    public synchronized void removeMember(String groupId, User user) {
        Group group = requireGroup(groupId);
        if (groupSheets.get(groupId).netOf(user.getId()) != 0 || !groupSheets.get(groupId).forUser(user.getId()).isEmpty()) {
            throw new IllegalStateException(user + " still has unsettled balances in " + group.getName());
        }
        group.removeMember(user);
    }

    // ---------------- FR4, FR5: add an expense ----------------

    /**
     * Workflow: validate -> compute splits (strategy) -> save expense -> update balances -> notify.
     * @param groupId null for an expense between friends
     * @param values  see SplitStrategy (null for EQUAL)
     */
    public synchronized Expense addExpense(String description, long totalAmount, User paidBy,
                                           List<User> participants, SplitType type,
                                           List<Double> values, String groupId) {
        // 1. validate
        if (totalAmount <= 0) throw new IllegalArgumentException("Amount must be positive");
        if (participants.isEmpty()) throw new IllegalArgumentException("Need at least one participant");
        if (participants.stream().distinct().count() != participants.size()) {
            throw new IllegalArgumentException("A participant is listed twice");
        }
        if (groupId != null) {
            Group group = requireGroup(groupId);
            if (!group.hasMember(paidBy) || !group.getMembers().containsAll(participants)) {
                throw new IllegalArgumentException("Everyone in the expense must be a member of " + group.getName());
            }
        }

        // 2. split (throws if the numbers do not add up)
        List<ExpenseSplit> splits = strategyFactory.get(type).split(totalAmount, participants, values);

        // 3. save the expense (history)
        Expense expense = new Expense("E" + expenseSeq.incrementAndGet(), description, totalAmount,
                paidBy, splits, type, groupId);
        expenses.add(expense);
        if (groupId != null) groups.get(groupId).addExpense(expense);

        // 4. update balances: every participant owes the payer their share
        for (ExpenseSplit s : splits) {
            overallSheet.add(paidBy.getId(), s.getUser().getId(), s.getAmount());
            if (groupId != null) groupSheets.get(groupId).add(paidBy.getId(), s.getUser().getId(), s.getAmount());
        }

        // 5. notify
        observers.forEach(o -> o.onExpenseAdded(expense));
        return expense;
    }

    // ---------------- FR8: settle up ----------------

    /** paidBy hands paidTo some money. A new Settlement is saved; the old expenses are NOT touched. */
    public synchronized Settlement settleUp(User paidBy, User paidTo, long amount, String groupId) {
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");
        if (paidBy.equals(paidTo)) throw new IllegalArgumentException("Cannot pay yourself");
        if (groupId != null) requireGroup(groupId);

        Settlement settlement = new Settlement("S" + settlementSeq.incrementAndGet(), paidBy, paidTo,
                amount, groupId, SettlementStatus.COMPLETED);
        settlements.add(settlement);

        // A payment is the mirror image of an expense: paidBy "paid", so paidTo now owes paidBy that much,
        // which cancels (part of) what paidBy owed paidTo.
        overallSheet.add(paidBy.getId(), paidTo.getId(), amount);
        if (groupId != null) groupSheets.get(groupId).add(paidBy.getId(), paidTo.getId(), amount);

        observers.forEach(o -> o.onSettled(settlement));
        return settlement;
    }

    // ---------------- FR6, FR7, FR9: queries ----------------

    /** Every non-zero balance this user is part of. groupId null = across everything. */
    public List<Balance> getBalances(User user, String groupId) {
        BalanceSheet sheet = sheetFor(groupId);
        List<Balance> result = new ArrayList<>();
        sheet.forUser(user.getId()).forEach((otherId, amt) -> {
            User other = users.get(otherId);
            // amt > 0: other owes user.   amt < 0: user owes other.
            result.add(amt > 0 ? new Balance(other, user, amt) : new Balance(user, other, -amt));
        });
        return result;
    }

    /** All balances inside a group (each pair listed once). */
    public List<Balance> getGroupBalances(String groupId) {
        BalanceSheet sheet = sheetFor(groupId);
        List<Balance> result = new ArrayList<>();
        for (String a : sheet.userIds()) {
            sheet.forUser(a).forEach((b, amt) -> {
                if (amt > 0) result.add(new Balance(users.get(b), users.get(a), amt)); // b owes a (listed once)
            });
        }
        return result;
    }

    /** Net position: positive = should receive, negative = should pay. */
    public long getNetBalance(User user, String groupId) {
        return sheetFor(groupId).netOf(user.getId());
    }

    public List<Expense> getExpenseHistory(String groupId) {
        if (groupId == null) return Collections.unmodifiableList(new ArrayList<>(expenses));
        return requireGroup(groupId).getExpenses();
    }

    public List<Settlement> getSettlementHistory() {
        return Collections.unmodifiableList(new ArrayList<>(settlements));
    }

    /** Extension: fewest payments that would clear the group (or everything when groupId is null). */
    public List<SuggestedPayment> simplifyDebts(String groupId) {
        return debtSimplifier.simplify(sheetFor(groupId), users);
    }

    public void printBalances(User user, String groupId) {
        System.out.println("Balances for " + user + (groupId == null ? " (overall)" : " (" + groups.get(groupId).getName() + ")") + ":");
        List<Balance> list = getBalances(user, groupId);
        if (list.isEmpty()) System.out.println("  all settled up");
        for (Balance b : list) {
            System.out.println("  " + b.getFromUser() + " owes " + b.getToUser() + " " + Money.format(b.getAmount()));
        }
    }

    private BalanceSheet sheetFor(String groupId) {
        if (groupId == null) return overallSheet;
        requireGroup(groupId);
        return groupSheets.get(groupId);
    }

    private Group requireGroup(String id) {
        Group g = groups.get(id);
        if (g == null) throw new IllegalArgumentException("No such group: " + id);
        return g;
    }
}
