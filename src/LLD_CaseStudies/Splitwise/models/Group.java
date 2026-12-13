package LLD_CaseStudies.Splitwise.models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Group {
    private final String id;
    private final String name;
    private final List<User> members = new ArrayList<>();
    private final List<Expense> expenses = new ArrayList<>();

    public Group(String id, String name, List<User> initialMembers) {
        this.id = id;
        this.name = name;
        this.members.addAll(initialMembers);
    }

    public void addMember(User user) {
        if (!members.contains(user)) members.add(user);
    }

    public void removeMember(User user) { members.remove(user); }
    public boolean hasMember(User user) { return members.contains(user); }
    public void addExpense(Expense expense) { expenses.add(expense); }

    public String getId() { return id; }
    public String getName() { return name; }
    public List<User> getMembers() { return Collections.unmodifiableList(members); }
    public List<Expense> getExpenses() { return Collections.unmodifiableList(expenses); }
}
