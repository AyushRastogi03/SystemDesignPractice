package LLD_CaseStudies.Splitwise.Service;

import LLD_CaseStudies.Splitwise.models.Expense;
import LLD_CaseStudies.Splitwise.models.Settlement;

/** Hook for notifications (email, push...). The core service does not know how they are delivered. */
public interface ExpenseObserver {
    void onExpenseAdded(Expense expense);
    void onSettled(Settlement settlement);
}
