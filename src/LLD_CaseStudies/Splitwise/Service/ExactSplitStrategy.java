package LLD_CaseStudies.Splitwise.Service;

import LLD_CaseStudies.Splitwise.models.ExpenseSplit;
import LLD_CaseStudies.Splitwise.models.User;

import java.util.ArrayList;
import java.util.List;

/** values = the exact amount in paise for each participant, in the same order. */
public class ExactSplitStrategy implements SplitStrategy {
    @Override
    public List<ExpenseSplit> split(long totalAmount, List<User> participants, List<Double> values) {
        if (values == null || values.size() != participants.size()) {
            throw new IllegalArgumentException("Need one amount per participant");
        }
        List<ExpenseSplit> splits = new ArrayList<>();
        long sum = 0;
        for (int i = 0; i < participants.size(); i++) {
            long amount = Math.round(values.get(i));
            if (amount < 0) throw new IllegalArgumentException("Amount cannot be negative");
            sum += amount;
            splits.add(new ExpenseSplit(participants.get(i), amount));
        }
        if (sum != totalAmount) {
            throw new IllegalArgumentException(
                    "Exact amounts add up to " + Money.format(sum) + " but the total is " + Money.format(totalAmount));
        }
        return splits;
    }
}
