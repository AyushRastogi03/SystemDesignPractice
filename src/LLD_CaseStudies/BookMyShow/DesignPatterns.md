# BookMyShow (first version) - design patterns


This first version is a plain data model, so there is no design pattern to point at. That is a normal first draft, not a mistake.

| Pattern | Where in the code | Why it is there |
|---|---|---|
| **Inheritance (not a GoF pattern)** | `User` (abstract) with `RegisteredUser` and `GuestUser` | Shared fields live in the parent. A guest and a registered user are different kinds of user. |
| **Index (not a pattern)** | `BookMyShow.movieMap` | A movie-name to shows map built once, so `searchShow` is a quick lookup. |

**Other ideas used (not named patterns):**

- Models only: `Movie`, `Show`, `Theater`, `Ticket`, `User`.

**Deliberately not used:**

- Strategy, Factory, Observer, State: nothing in this version needs them yet.
- **What the improved version adds:** see `BookMyShowNew/UML_Diagram.md` (Strategy for payment and refunds, Factory, Observer, Facade, State, locks and idempotency).
