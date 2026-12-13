package LLD_CaseStudies.Splitwise;

import LLD_CaseStudies.Splitwise.Enums.SplitType;
import LLD_CaseStudies.Splitwise.Service.ConsoleNotifier;
import LLD_CaseStudies.Splitwise.Service.Money;
import LLD_CaseStudies.Splitwise.Service.SplitwiseService;
import LLD_CaseStudies.Splitwise.models.Balance;
import LLD_CaseStudies.Splitwise.models.Expense;
import LLD_CaseStudies.Splitwise.models.Group;
import LLD_CaseStudies.Splitwise.models.Settlement;
import LLD_CaseStudies.Splitwise.models.SuggestedPayment;
import LLD_CaseStudies.Splitwise.models.User;

import java.util.List;

public class SplitwiseMain {
    public static void main(String[] args) {
        SplitwiseService app = new SplitwiseService();
        app.addObserver(new ConsoleNotifier());

        // FR1: users
        User rahul = app.registerUser("u1", "Rahul", "rahul@example.com");
        User ayush = app.registerUser("u2", "Ayush", "ayush@example.com");
        User priya = app.registerUser("u3", "Priya", "priya@example.com");
        User neha = app.registerUser("u4", "Neha", "neha@example.com");

        // FR2: group
        Group goa = app.createGroup("Goa Trip", List.of(rahul, ayush, priya, neha));
        String g = goa.getId();

        System.out.println("== 1. EQUAL: Rahul pays Rs 1200 dinner for all four (Rs 300 each) ==");
        app.addExpense("Dinner", Money.ofRupees(1200), rahul, List.of(rahul, ayush, priya, neha),
                SplitType.EQUAL, null, g);

        System.out.println("\n== 2. EXACT: Ayush pays Rs 600 for Ayush, Priya, Neha (Rs 100 / 200 / 300) ==");
        app.addExpense("Boat ride", Money.ofRupees(600), ayush, List.of(ayush, priya, neha),
                SplitType.EXACT, List.of(100.0 * 100, 200.0 * 100, 300.0 * 100), g);

        System.out.println("\n== 3. PERCENTAGE: Priya pays Rs 500 cab (Rahul 50%, Priya 30%, Neha 20%) ==");
        app.addExpense("Cab", Money.ofRupees(500), priya, List.of(rahul, priya, neha),
                SplitType.PERCENTAGE, List.of(50.0, 30.0, 20.0), g);

        System.out.println("\n== 4. Odd amount: Neha pays Rs 100 snacks for Neha, Rahul, Ayush (no paisa lost) ==");
        app.addExpense("Snacks", Money.ofRupees(100), neha, List.of(neha, rahul, ayush),
                SplitType.EQUAL, null, g);

        // FR7: balances
        System.out.println("\n== Balances in the group ==");
        for (Balance b : app.getGroupBalances(g)) {
            System.out.println("  " + b.getFromUser() + " owes " + b.getToUser() + " " + Money.format(b.getAmount()));
        }
        System.out.println("\n== Net position (+ receives, - pays) ==");
        for (User u : List.of(rahul, ayush, priya, neha)) {
            System.out.println("  " + u + ": " + Money.format(app.getNetBalance(u, g)));
        }

        // FR8: settle up
        System.out.println("\n== Ayush pays Rahul Rs 100 ==");
        app.settleUp(ayush, rahul, Money.ofRupees(100), g);
        app.printBalances(ayush, g);

        // FR9: history
        System.out.println("\n== Expense history ==");
        for (Expense e : app.getExpenseHistory(g)) {
            System.out.println("  " + e.getId() + " " + e.getDescription() + " " + Money.format(e.getTotalAmount())
                    + " paid by " + e.getPaidBy() + " (" + e.getSplitType() + ")");
        }
        for (Settlement s : app.getSettlementHistory()) {
            System.out.println("  " + s.getId() + " " + s.getPaidBy() + " paid " + s.getPaidTo()
                    + " " + Money.format(s.getAmount()) + " [" + s.getStatus() + "]");
        }

        // Extension: simplify debts
        System.out.println("\n== Simplified payments that would clear the group ==");
        for (SuggestedPayment p : app.simplifyDebts(g)) {
            System.out.println("  " + p.getFrom() + " pays " + p.getTo() + " " + Money.format(p.getAmount()));
        }

        // Rules
        System.out.println("\n== Bad input is rejected ==");
        try {
            app.addExpense("Bad", Money.ofRupees(100), rahul, List.of(rahul, ayush),
                    SplitType.PERCENTAGE, List.of(60.0, 30.0), null);
        } catch (IllegalArgumentException e) {
            System.out.println("  rejected: " + e.getMessage());
        }
        try {
            app.removeMember(g, rahul);
        } catch (IllegalStateException e) {
            System.out.println("  rejected: " + e.getMessage());
        }
    }
}
