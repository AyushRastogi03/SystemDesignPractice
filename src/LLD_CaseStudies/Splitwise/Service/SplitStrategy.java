package LLD_CaseStudies.Splitwise.Service;

import LLD_CaseStudies.Splitwise.models.ExpenseSplit;
import LLD_CaseStudies.Splitwise.models.User;

import java.util.List;

/** Turns "total + participants + values" into one ExpenseSplit per participant. The sum of the splits must equal the total. */
public interface SplitStrategy {
    /**
     * @param values meaning depends on the strategy: ignored for EQUAL, exact paise for EXACT, percentages for PERCENTAGE
     * @throws IllegalArgumentException if the input does not add up
     */
    List<ExpenseSplit> split(long totalAmount, List<User> participants, List<Double> values);
}
