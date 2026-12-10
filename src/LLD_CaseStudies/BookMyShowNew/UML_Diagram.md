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
