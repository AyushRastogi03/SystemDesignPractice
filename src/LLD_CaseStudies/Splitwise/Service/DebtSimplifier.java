package LLD_CaseStudies.Splitwise.Service;

import LLD_CaseStudies.Splitwise.models.SuggestedPayment;
import LLD_CaseStudies.Splitwise.models.User;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Minimises the NUMBER of payments needed to clear a BalanceSheet.
 * Idea: only each person's net position matters. Repeatedly match the biggest debtor with the biggest creditor.
 * Every step clears at least one person, so at most (n - 1) payments are needed.
 * (Finding the true minimum is NP-hard; this greedy is what Splitwise-style apps use.)
 */
public class DebtSimplifier {
    private static class Entry {
        final User user;
        long amount; // always positive here
        Entry(User user, long amount) { this.user = user; this.amount = amount; }
    }

    public List<SuggestedPayment> simplify(BalanceSheet sheet, Map<String, User> usersById) {
        PriorityQueue<Entry> creditors = new PriorityQueue<>(Comparator.comparingLong((Entry e) -> e.amount).reversed());
        PriorityQueue<Entry> debtors = new PriorityQueue<>(Comparator.comparingLong((Entry e) -> e.amount).reversed());

        for (String id : sheet.userIds()) {
            long net = sheet.netOf(id);
            if (net > 0) creditors.add(new Entry(usersById.get(id), net));
            else if (net < 0) debtors.add(new Entry(usersById.get(id), -net));
        }

        List<SuggestedPayment> result = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Entry creditor = creditors.poll();
            Entry debtor = debtors.poll();
            long pay = Math.min(creditor.amount, debtor.amount);
            result.add(new SuggestedPayment(debtor.user, creditor.user, pay));
            creditor.amount -= pay;
            debtor.amount -= pay;
            if (creditor.amount > 0) creditors.add(creditor);
            if (debtor.amount > 0) debtors.add(debtor);
        }
        return result;
    }
}
