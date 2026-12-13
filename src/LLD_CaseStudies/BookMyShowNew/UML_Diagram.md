# BookMyShow - UML

## 1. Complete flow (sequence diagram)

```mermaid
sequenceDiagram
    autonumber
    actor U as User
    participant C as CatalogService
    participant B as BookingService
    participant L as SeatLockProvider
    participant P as PaymentService
    participant G as PaymentStrategy (gateway)
    participant N as NotificationService
    participant M as MaintenanceScheduler

    Note over U,L: 1. Browse
    U->>C: moviesIn(cityId)
    C-->>U: movies
    U->>C: showsFor(cityId, movieId)
    C-->>U: shows
    U->>B: seatMap(show)
    B->>L: seatMap(show)
    L-->>B: AVAILABLE / LOCKED / BOOKED per seat
    B-->>U: seat map

    Note over U,L: 2. Hold seats for 5 minutes
    U->>B: createBooking(user, show, seatIds)
    B->>L: tryLock(show, seats, bookingId, expiresAt)
    alt any seat is taken
        L-->>B: false, nothing is locked
        B-->>U: SeatUnavailableException
    else all seats are free
        L-->>B: true, seats LOCKED
        B-->>U: Booking PENDING
    end

    Note over U,N: 3. Pay
    U->>B: pay(bookingId, method)
    Note over B: booking must be PENDING, not expired,<br/>with no payment already in progress
    B->>P: create(bookingId, amount, method)
    P-->>B: Payment PENDING (saved before charging)
    B->>P: charge(payment)
    P->>G: pay(paymentId, amount)
    G-->>P: SUCCESS, FAILED or no answer
    P-->>B: result
    B->>B: handlePaymentResult(paymentId, result)

    alt SUCCESS
        B->>L: confirm(show, seats, bookingId)
        alt lock still held
            L-->>B: true, seats BOOKED
            Note over B: Booking CONFIRMED
            B->>N: CONFIRMED (email, SMS)
        else lock expired
            L-->>B: false
            B->>L: release(show, seats, bookingId)
            Note over B: Booking EXPIRED
            B->>P: processRefund(payment)
            P->>G: refund(paymentId, amount)
            B->>N: EXPIRED_AFTER_PAYMENT
        end
    else FAILED
        B->>L: release(show, seats, bookingId)
        Note over B: Booking FAILED
        B->>N: PAYMENT_FAILED
    else no answer
        Note over B: Booking and Payment stay PENDING
    end
    B-->>U: Payment

    Note over B,M: 4. Background recovery (user left, or answer was lost)
    loop every interval
        M->>B: expireStaleBookings()
        B->>L: release(seats of expired bookings)
        M->>B: reconcilePayments()
        B->>P: queryGateway(pending payment)
        P->>G: checkStatus(paymentId)
        G-->>P: status
        P-->>B: status
        B->>B: handlePaymentResult(paymentId, status)
        B->>P: processRefund(refunds still pending)
    end

    Note over U,N: 5. Cancel
    U->>B: cancel(userId, bookingId)
    Note over B: must be the owner and CONFIRMED,<br/>CancellationPolicy decides the refund
    alt less than 2 hours before the show
        B-->>U: rejected
    else allowed
        Note over B: Booking CANCELLED
        B->>L: release(show, seats, bookingId)
        B->>P: processRefund(payment)
        P->>G: refund(paymentId, refundAmount)
        B->>N: CANCELLED
        B-->>U: refund amount
    end

    Note over U,B: 6. History
    U->>B: history(userId)
    B-->>U: bookings, newest first
```

## 2. Class diagram

`*--` composition, `o--` aggregation, `-->` reference, `<|..` implements, `<|--` extends

```mermaid
classDiagram
    direction LR

    City "1" o-- "*" Theatre
    Theatre "1" *-- "*" Screen
    Screen "1" *-- "*" Seat
    Show "*" --> "1" Movie
    Show "*" --> "1" Screen
    Show "1" *-- "*" ShowSeat
    ShowSeat "*" --> "1" Seat
    Booking "*" --> "1" User
    Booking "*" --> "1" Show
    Booking "1" --> "1..*" ShowSeat
    Payment "*" --> "1" Booking : bookingId

    CatalogService --> City
    CatalogService --> Show : schedules
    BookingService --> Booking : manages
    BookingService --> SeatLockProvider
    BookingService --> PaymentService
    BookingService --> CancellationPolicy
    BookingService --> BookingObserver : notifies
    MaintenanceScheduler --> BookingService
    PaymentService --> Payment : manages
    PaymentService --> PaymentStrategyFactory
    PaymentStrategyFactory --> PaymentStrategy

    SeatLockProvider <|.. InMemorySeatLockProvider
    CancellationPolicy <|.. TimeBasedCancellationPolicy
    PaymentStrategy <|.. SimulatedPayment
    SimulatedPayment <|-- UpiPayment
    SimulatedPayment <|-- CreditCardPayment
    SimulatedPayment <|-- DebitCardPayment
    BookingObserver <|.. NotificationService
    NotificationService --> NotificationChannel
    NotificationChannel <|.. EmailChannel
    NotificationChannel <|.. SmsChannel

    class Seat {
        seatNumber
        SeatCategory category
    }
    class Show {
        startTime
        endTime
    }
    class ShowSeat {
        price
        ShowSeatStatus status
        bookingId
        lockExpiresAt
        +statusAt(now)
    }
    class Booking {
        totalAmount
        BookingStatus status
        expiresAt
        +confirm()
        +fail()
        +expire()
        +cancel()
    }
    class Payment {
        amount
        PaymentMethod method
        PaymentStatus status
        refundAmount
    }
    class SeatLockProvider {
        <<interface>>
        +tryLock()
        +confirm()
        +release()
        +seatMap()
    }
    class BookingService {
        +createBooking()
        +pay()
        +handlePaymentResult()
        +cancel()
        +history()
        +expireStaleBookings()
        +reconcilePayments()
    }
    class PaymentStrategy {
        <<interface>>
        +pay()
        +checkStatus()
        +refund()
    }
    class CancellationPolicy {
        <<interface>>
        +refundFor()
    }
    class BookingObserver {
        <<interface>>
        +onEvent()
    }
    class NotificationChannel {
        <<interface>>
        +send()
    }
```

## 3. Design patterns used

This design uses the most patterns of all the case studies, because it has real extension points: several payment methods, refund rules, notification channels and a lock store that may move to Redis.

| Pattern | Where in the code | Why it is there |
|---|---|---|
| **Strategy (payment)** | `PaymentStrategy` with `UpiPayment`, `CreditCardPayment`, `DebitCardPayment` | Each method pays, checks status and refunds in its own class but is used in exactly the same way. |
| **Factory (registry style)** | `PaymentStrategyFactory` | Built from a list of strategies and looked up by `PaymentMethod`. A new method is registered here with no change to the booking flow. |
| **Template Method (light)** | `SimulatedPayment` (base of the three payment classes) | Fixed flow: remember each `paymentId` so a retry never charges twice. The hook `outcome()` is overridden by the demo to simulate a declined card. |
| **Strategy (refund rules)** | `CancellationPolicy` with `TimeBasedCancellationPolicy` | Refund rules can differ per theatre or offer. Plug in another policy without editing `BookingService`. |
| **Strategy (pluggable provider)** | `SeatLockProvider` with `InMemorySeatLockProvider` | The only place that changes seat state. Swap for a database or Redis version to run several app instances. |
| **Observer** | `BookingObserver` with `NotificationService` | `BookingService` publishes events (CONFIRMED, PAYMENT_FAILED, CANCELLED, EXPIRED_AFTER_PAYMENT) and does not know who listens. One failing observer cannot undo a booking. |
| **Strategy (channels)** | `NotificationChannel` with `EmailChannel`, `SmsChannel` | `NotificationService` sends the same message on every channel. WhatsApp later is one new class added to the list. |
| **Facade** | `BookingService` (booking flow) and `CatalogService` (browsing) | The outside world calls these. They coordinate lock, payment, policy and observers. |
| **State (enum based)** | `Booking` with `BookingStatus` | PENDING to CONFIRMED to CANCELLED, or PENDING to FAILED or EXPIRED. Transitions happen only inside `synchronized(booking)`. |

How the pieces connect:

```mermaid
classDiagram
    direction LR
    class BookingService {
        <<facade>>
    }
    class PaymentStrategyFactory
    class PaymentStrategy {
        <<interface>>
    }
    class SimulatedPayment {
        <<abstract>>
    }
    class UpiPayment
    class CreditCardPayment
    class DebitCardPayment
    class CancellationPolicy {
        <<interface>>
    }
    class TimeBasedCancellationPolicy
    class SeatLockProvider {
        <<interface>>
    }
    class InMemorySeatLockProvider
    class BookingObserver {
        <<interface>>
    }
    class NotificationService
    class NotificationChannel {
        <<interface>>
    }
    class EmailChannel
    class SmsChannel
    BookingService --> PaymentStrategyFactory : pick payment
    PaymentStrategyFactory --> PaymentStrategy : returns
    PaymentStrategy <|.. SimulatedPayment
    SimulatedPayment <|-- UpiPayment
    SimulatedPayment <|-- CreditCardPayment
    SimulatedPayment <|-- DebitCardPayment
    BookingService --> CancellationPolicy : refund amount
    CancellationPolicy <|.. TimeBasedCancellationPolicy
    BookingService --> SeatLockProvider : hold / confirm / release
    SeatLockProvider <|.. InMemorySeatLockProvider
    BookingService --> BookingObserver : publishes events
    BookingObserver <|.. NotificationService
    NotificationService --> NotificationChannel : sends on each
    NotificationChannel <|.. EmailChannel
    NotificationChannel <|.. SmsChannel
```

**Other ideas used (not named patterns):**

- **Idempotency key:** `paymentId` is sent with every payment, refund and status check, so a retry is safe.
- **Per-show locking:** `InMemorySeatLockProvider` locks one show at a time, so two shows never wait for each other.
- **Lock with expiry:** a seat is held for 5 minutes, then `MaintenanceScheduler` (a background job) expires abandoned bookings and reconciles unanswered payments.
- **Injected `Clock`:** time is passed in, so the demo and tests can move time forward.

**Deliberately not used:**

- **Singleton:** services are created once in `BookMyShowNewMain` and passed in.
- **Builder:** constructors validate their input and are short enough.
- **State as classes:** an enum plus a lock is enough for five booking states.
