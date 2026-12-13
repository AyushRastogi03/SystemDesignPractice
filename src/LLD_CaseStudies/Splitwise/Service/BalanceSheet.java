package LLD_CaseStudies.Splitwise.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Who owes whom, as net pairwise amounts.
 * balance(a, b) > 0 means b owes a that much. balance(b, a) is always the exact negative.
 * Only net amounts are stored, so "A owes B 100" and "B owes A 30" collapse into "A owes B 70".
 */
public class BalanceSheet {
    private final Map<String, Map<String, Long>> balances = new HashMap<>();

    /** debtor now owes creditor "amount" more. */
    public synchronized void add(String creditorId, String debtorId, long amount) {
        if (creditorId.equals(debtorId) || amount == 0) return;
        balances.computeIfAbsent(creditorId, k -> new HashMap<>()).merge(debtorId, amount, Long::sum);
        balances.computeIfAbsent(debtorId, k -> new HashMap<>()).merge(creditorId, -amount, Long::sum);
    }

    /** What b owes a (negative if a owes b). */
    public synchronized long get(String aId, String bId) {
        return balances.getOrDefault(aId, Map.of()).getOrDefault(bId, 0L);
    }

    /** Everyone this user has a non-zero balance with. The returned map is a copy. */
    public synchronized Map<String, Long> forUser(String userId) {
        Map<String, Long> result = new HashMap<>();
        balances.getOrDefault(userId, Map.of()).forEach((other, amt) -> {
            if (amt != 0) result.put(other, amt);
        });
        return result;
    }

    /** Positive = the world owes this user; negative = this user owes the world. */
    public synchronized long netOf(String userId) {
        return balances.getOrDefault(userId, Map.of()).values().stream().mapToLong(Long::longValue).sum();
    }

    public synchronized java.util.Set<String> userIds() { return new java.util.HashSet<>(balances.keySet()); }
}
