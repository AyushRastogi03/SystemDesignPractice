package LLD_CaseStudies.Splitwise.Service;

import LLD_CaseStudies.Splitwise.models.Expense;
import LLD_CaseStudies.Splitwise.models.ExpenseSplit;
import LLD_CaseStudies.Splitwise.models.Settlement;

public class ConsoleNotifier implements ExpenseObserver {
    @Override
    public void onExpenseAdded(Expense expense) {
        for (ExpenseSplit s : expense.getSplits()) {
            if (s.getUser().equals(expense.getPaidBy())) continue;
            System.out.println("  [notify " + s.getUser() + "] You owe " + expense.getPaidBy() + " "
                    + Money.format(s.getAmount()) + " for '" + expense.getDescription() + "'");
        }
    }

    @Override
    public void onSettled(Settlement s) {
        System.out.println("  [notify " + s.getPaidTo() + "] " + s.getPaidBy() + " paid you " + Money.format(s.getAmount()));
    }
}
