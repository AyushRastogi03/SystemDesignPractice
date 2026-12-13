# Splitwise - UML

## 1. Big picture

```mermaid
flowchart LR
    U([Client / main]) --> S[SplitwiseService]
    S -->|which split?| F[[SplitStrategyFactory]]
    F --> E1[EqualSplitStrategy]
    F --> E2[ExactSplitStrategy]
    F --> E3[PercentageSplitStrategy]
    S -->|updates| B[(BalanceSheet<br/>overall + one per group)]
    S -->|saves history| H[(Expenses + Settlements)]
    S -->|simplify| D[DebtSimplifier]
    S -->|events| O[[ExpenseObserver<br/>ConsoleNotifier]]
```

## 2. Class diagram

```mermaid
classDiagram
    direction LR

    class User {
        -String id
        -String name
        -String email
    }
    class Group {
        -String id
        -String name
        -List~User~ members
        -List~Expense~ expenses
        +addMember(User)
        +removeMember(User)
    }
    class Expense {
        -String id
        -String description
        -long totalAmount
        -User paidBy
        -List~ExpenseSplit~ splits
        -SplitType splitType
        -String groupId
    }
    class ExpenseSplit {
        -User user
        -long amount
    }
    class Settlement {
        -String id
        -User paidBy
        -User paidTo
        -long amount
        -String groupId
        -SettlementStatus status
    }
    class Balance {
        -User fromUser
        -User toUser
        -long amount
    }
    class SuggestedPayment {
        -User from
        -User to
        -long amount
    }
    class SplitType {
        <<enumeration>>
        EQUAL
        EXACT
        PERCENTAGE
    }
    class SettlementStatus {
        <<enumeration>>
        PENDING
        COMPLETED
        FAILED
    }
    class SplitStrategy {
        <<interface>>
        +split(total, participants, values) List~ExpenseSplit~
    }
    class EqualSplitStrategy
    class ExactSplitStrategy
    class PercentageSplitStrategy
    class SplitStrategyFactory {
        +get(SplitType) SplitStrategy
    }
    class BalanceSheet {
        +add(creditorId, debtorId, amount)
        +get(aId, bId) long
        +netOf(userId) long
        +forUser(userId) Map
    }
    class DebtSimplifier {
        +simplify(BalanceSheet, users) List~SuggestedPayment~
    }
    class ExpenseObserver {
        <<interface>>
        +onExpenseAdded(Expense)
        +onSettled(Settlement)
    }
    class ConsoleNotifier
    class SplitwiseService {
        +registerUser()
        +createGroup()
        +addMember()
        +removeMember()
        +addExpense()
        +settleUp()
        +getBalances()
        +getGroupBalances()
        +getExpenseHistory()
        +simplifyDebts()
    }

    Group "1" o-- "many" User : members
    Group "1" o-- "many" Expense
    Expense "1" *-- "many" ExpenseSplit
    Expense --> User : paidBy
    ExpenseSplit --> User
    Expense --> SplitType
    Settlement --> User : paidBy / paidTo
    Settlement --> SettlementStatus
    SplitStrategy <|.. EqualSplitStrategy
    SplitStrategy <|.. ExactSplitStrategy
    SplitStrategy <|.. PercentageSplitStrategy
    SplitStrategyFactory --> SplitStrategy
    ExpenseObserver <|.. ConsoleNotifier
    SplitwiseService --> SplitStrategyFactory
    SplitwiseService --> BalanceSheet
    SplitwiseService --> DebtSimplifier
    SplitwiseService --> ExpenseObserver
    SplitwiseService ..> Balance : returns
    DebtSimplifier ..> SuggestedPayment : returns
```

## 3. Add expense - sequence

```mermaid
sequenceDiagram
    participant C as Client
    participant S as SplitwiseService
    participant F as SplitStrategyFactory
    participant ST as SplitStrategy
    participant B as BalanceSheet
    participant O as Observers

    C->>S: addExpense(Rahul pays 1200, 4 people, EQUAL)
    S->>S: validate
    S->>F: get(EQUAL)
    F-->>S: EqualSplitStrategy
    S->>ST: split(1200, participants)
    ST-->>S: 4 x ExpenseSplit(300)
    S->>S: save Expense
    S->>B: add(Rahul, Ayush, 300) ... for each person
    S->>O: onExpenseAdded
```

## 4. Design patterns used

Four classic patterns, each added because it solves a real problem here. Nothing is added just to look clever.

| Pattern | Where in the code | Why it is there |
|---|---|---|
| **Strategy** | `SplitStrategy` with `EqualSplitStrategy`, `ExactSplitStrategy`, `PercentageSplitStrategy` | Three ways to divide a bill. Each lives in its own class, so `SplitwiseService` has no `if/else` on the split type. A new type (SHARES) is one new class. |
| **Factory** | `SplitStrategyFactory` | Maps a `SplitType` to the right strategy, so the service never names a concrete strategy class. |
| **Facade** | `SplitwiseService` | One entry point (`addExpense`, `settleUp`, `getBalances`...). Callers never touch `BalanceSheet`, the factory or the simplifier. |
| **Observer** | `ExpenseObserver` with `ConsoleNotifier` | The service announces 'expense added' and 'settled' and does not know how it is delivered. Email or push is a new observer. |

How the pieces connect:

```mermaid
classDiagram
    direction LR
    class SplitwiseService {
        <<facade>>
    }
    class SplitStrategyFactory
    class SplitStrategy {
        <<interface>>
    }
    class EqualSplitStrategy
    class ExactSplitStrategy
    class PercentageSplitStrategy
    class ExpenseObserver {
        <<interface>>
    }
    class ConsoleNotifier
    SplitwiseService --> SplitStrategyFactory : asks which strategy
    SplitStrategyFactory --> SplitStrategy : returns
    SplitStrategy <|.. EqualSplitStrategy
    SplitStrategy <|.. ExactSplitStrategy
    SplitStrategy <|.. PercentageSplitStrategy
    SplitwiseService --> ExpenseObserver : notifies
    ExpenseObserver <|.. ConsoleNotifier
```

**Other ideas used (not named patterns):**

- **Immutable history:** `Expense` and `Settlement` are never edited; `Expense` exposes its splits as an unmodifiable list.
- **Read model:** `BalanceSheet` is a fast summary kept up to date from the history. `Balance` and `SuggestedPayment` are plain result objects.
- **Greedy algorithm:** `DebtSimplifier` matches the biggest debtor with the biggest creditor (at most n-1 payments).
- **Coarse locking:** every mutating method of `SplitwiseService` is `synchronized`.

**Deliberately not used:**

- Singleton, Builder, State, Command: nothing in version 1 needs them. Command or event sourcing would matter only for undo or delete-expense.
