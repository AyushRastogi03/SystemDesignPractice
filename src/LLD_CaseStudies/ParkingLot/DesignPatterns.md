# Parking Lot - design patterns


One real pattern (Strategy) plus a lot of concurrency technique. `RequirementGathering` lists more patterns as possibilities, but only these are in the code.

| Pattern | Where in the code | Why it is there |
|---|---|---|
| **Strategy** | `PricingStrategy` with `DefaultHourlyPricing` | How the fee is calculated (rate per started hour). It is injected into `ParkingManager`, so surge or weekend pricing is a new class. |
| **Manager / Facade** | `ParkingManager` | Single entry point: `parkVehicle`, `confirmPayment`, `unpark`. It owns the spot map, ticket map and free-spot queues. |
| **State (enum based)** | `SpotStatus` (AVAILABLE, RESERVED, OCCUPIED) and `TicketStatus` | A spot moves AVAILABLE to RESERVED to OCCUPIED and back. Every change happens while holding that spot's lock. |

How the pieces connect:

```mermaid
classDiagram
    direction LR
    class ParkingManager {
        <<facade>>
    }
    class PricingStrategy {
        <<interface>>
    }
    class DefaultHourlyPricing
    class ParkingSpot
    class ParkingTicket
    ParkingManager --> PricingStrategy : fee on unpark
    PricingStrategy <|.. DefaultHourlyPricing
    ParkingManager --> ParkingSpot : lock, change status
    ParkingManager --> ParkingTicket : create, close
```

**Other ideas used (not named patterns):**

- **One lock per spot** (`ReentrantLock`) with `tryLock`, so two cars cannot get the same spot and a busy spot is skipped.
- **Free list per spot type** (`ConcurrentLinkedQueue` in an `EnumMap`) for quick allocation.
- **Reservation timeout:** `ScheduledExecutorService` frees a RESERVED spot if payment never arrives.

**Deliberately not used:**

- **Singleton, Factory, Observer, SpotAllotmentStrategy:** named in `RequirementGathering` as options but not in the code.
- **Good next step:** `mapVehicleToSpotType` (a `switch`) and `allocateSpot` are where a `SpotAllocationStrategy` would go, for example nearest-to-gate.
