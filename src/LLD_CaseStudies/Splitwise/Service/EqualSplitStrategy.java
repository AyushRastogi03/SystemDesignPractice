package LLD_CaseStudies.Splitwise.Service;

import LLD_CaseStudies.Splitwise.models.ExpenseSplit;
import LLD_CaseStudies.Splitwise.models.User;

import java.util.ArrayList;
import java.util.List;

public class EqualSplitStrategy implements SplitStrategy {
    @Override
    public List<ExpenseSplit> split(long totalAmount, List<User> participants, List<Double> values) {
        int n = participants.size();
        long share = totalAmount / n;
        long remainder = totalAmount % n; // leftover paise go one each to the first few people
        List<ExpenseSplit> splits = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            splits.add(new ExpenseSplit(participants.get(i), share + (i < remainder ? 1 : 0)));
        }
        return splits;
    }
}
