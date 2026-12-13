# Design patterns across all case studies

Y = used in the code. Planned = written in the docs but not in the code yet. Blank = not used.
Details and diagrams are in each design's `UML_Diagram.md` (or `DesignPatterns.md`).

| Pattern | Splitwise | ElevatorSystem | BookMyShowNew | ParkingLot | ParkingLotNew | BookMyShow (v1) |
|---|---|---|---|---|---|---|
| Strategy | Y split types | Y selection and movement | Y payment, refund, lock provider, channels | Y pricing | Y payment (not wired in yet); pricing and allocation planned | |
| Factory | Y `SplitStrategyFactory` | | Y `PaymentStrategyFactory` | planned | | |
| Facade | Y `SplitwiseService` | Y `ElevatorScheduler` | Y `BookingService` | Y `ParkingManager` | Y `ParkingManagerService` | |
| Observer | Y `ExpenseObserver` | | Y `BookingObserver` | planned | | |
| Template Method | | | Y light, `SimulatedPayment` | | | |
| State (enum based) | | Y status, direction | Y `BookingStatus` | Y `SpotStatus`, `TicketStatus` | Y `SpotState`, `TicketStatus` | |
| Singleton | | | | planned | | |

Rule of thumb for an interview: name a pattern only together with the problem it solves.
- "Several ways to do one thing, chosen at run time" is Strategy.
- "Picking the right one without if/else" is Factory.
- "One simple front door to many classes" is Facade.
- "Tell whoever is interested without knowing who" is Observer.
