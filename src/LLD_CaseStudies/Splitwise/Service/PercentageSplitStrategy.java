package LLD_CaseStudies.Splitwise.Service;

import LLD_CaseStudies.Splitwise.models.ExpenseSplit;
import LLD_CaseStudies.Splitwise.models.User;

import java.util.ArrayList;
import java.util.List;

/** values = percentage for each participant, in the same order. Must add up to 100. */
public class PercentageSplitStrategy implements SplitStrategy {
    @Override
    public List<ExpenseSplit> split(long totalAmount, List<User> participants, List<Double> values) {
        if (values == null || values.size() != participants.size()) {
            throw new IllegalArgumentException("Need one percentage per participant");
        }
        double percentSum = 0;
        for (double p : values) {
            if (p < 0) throw new IllegalArgumentException("Percentage cannot be negative");
            percentSum += p;
        }
        if (Math.abs(percentSum - 100.0) > 1e-9) {
            throw new IllegalArgumentException("Percentages add up to " + percentSum + ", not 100");
        }
        List<ExpenseSplit> splits = new ArrayList<>();
        long assigned = 0;
        for (int i = 0; i < participants.size(); i++) {
            long amount = Math.round(totalAmount * values.get(i) / 100.0);
            assigned += amount;
            splits.add(new ExpenseSplit(participants.get(i), amount));
        }
        // Rounding can leave us a paisa or two off. The first person absorbs the difference so the sum is exact.
        long diff = totalAmount - assigned;
        if (diff != 0) {
            ExpenseSplit first = splits.get(0);
            splits.set(0, new ExpenseSplit(first.getUser(), first.getAmount() + diff));
        }
        return splits;
    }
}
