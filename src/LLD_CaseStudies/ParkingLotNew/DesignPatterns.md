# Parking Lot (new) - design patterns


Strategy is declared for payment, but be careful: it is not wired in yet. Most of the effort here went into thread safety.

| Pattern | Where in the code | Why it is there |
|---|---|---|
| **Strategy (declared)** | `PaymentMethodStrategy` with `UPIPayment` | The idea is one class per payment method. Today only UPI exists and `ParkingManagerService` does not call it yet; payment is simulated inside `makePaymentAndReleaseSpot`. |
| **Service / Facade** | `ParkingManagerService` | Single entry point: `parkVehicle`, `calculateAmount`, `makePaymentAndReleaseSpot`. |
| **State (enum based)** | `SpotState`, `TicketStatus` | Spot: AVAILABLE to OCCUPIED and back. Ticket: ACTIVE to CLOSED. |

How the pieces connect:

```mermaid
classDiagram
    direction LR
    class ParkingManagerService {
        <<facade>>
    }
    class ParkingSpot {
        +tryOccupy()
        +release()
    }
    class Ticket {
        lifecycleLock
    }
    class PaymentMethodStrategy {
        <<interface>>
    }
    class UPIPayment
    ParkingManagerService --> ParkingSpot : claim / release
    ParkingManagerService --> Ticket : activeTickets map
    PaymentMethodStrategy <|.. UPIPayment
```

**Other ideas used (not named patterns):**

- **Atomic claim:** `ParkingSpot.tryOccupy()` returns true for only one caller, using a `ReentrantLock`.
- **Re-check under lock:** `Ticket.lifecycleLock` plus a second check that the ticket is still ACTIVE stops a double exit or double payment.
- **Roll back on failure:** if creating the ticket fails, the claimed spot is released.
- **`ConcurrentHashMap`** holds the active tickets.

**Deliberately not used:**

- **Planned in `RequirementGathering` but not coded:** `PricingStrategy` (the rate is the constant `HOURLY_RATE = 20`) and `ParkingSpotAllocationStrategy` (`claimAvailableSpot` simply scans the floors).
- **Next step:** wire `PaymentMethodStrategy` into `makePaymentAndReleaseSpot` with a small factory, as BookMyShowNew does.
