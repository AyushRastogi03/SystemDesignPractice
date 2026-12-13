# Elevator System - UML

## 1. Big picture

Who talks to whom. A button press goes to the scheduler, the scheduler picks one elevator, and that elevator's controller moves it.

```mermaid
flowchart LR
    P1([Person on a floor]) -->|hall button: floor + UP or DOWN| S[ElevatorScheduler]
    P2([Person inside an elevator]) -->|floor button| S
    S -->|which elevator?| SEL[[ElevatorSelectionStrategy<br/>NearestElevatorStrategy]]
    S -->|gives the request to one| C1[ElevatorController 1]
    S --> C2[ElevatorController 2]
    C1 -->|when to turn around?| MOV[[ElevatorMovementStrategy<br/>LOOK or SCAN]]
    C2 --> MOV
    C1 -->|moves| E1[Elevator 1<br/>floor, direction, status, door]
    C2 -->|moves| E2[Elevator 2]
    B[(Building<br/>floors + elevators)] -.-> S
```

## 2. Class diagram

```mermaid
classDiagram
    direction LR

    class Building {
        -List~Floor~ floors
        -List~Elevator~ elevators
        +hasFloor(int floorNumber) boolean
        +getFloors() List~Floor~
        +getElevators() List~Elevator~
    }

    class Floor {
        -int floorNumber
        +getFloorNumber() int
    }

    class Elevator {
        -int id
        -int currentFloor
        -Direction direction
        -ElevatorStatus status
        -Door door
        +getId() int
        +getCurrentFloor() int
        +setCurrentFloor(int floor)
        +getDirection() Direction
        +setDirection(Direction direction)
        +getStatus() ElevatorStatus
        +setStatus(ElevatorStatus status)
        +getDoor() Door
    }

    class Door {
        -DoorStatus status
        +open()
        +close()
        +getStatus() DoorStatus
    }

    class ElevatorRequest {
        -int floor
        -Direction direction
        -RequestType type
        +ElevatorRequest(int floor, Direction direction)
        +ElevatorRequest(int floor)
        +getFloor() int
        +getDirection() Direction
        +getType() RequestType
    }

    class ElevatorScheduler {
        -Building building
        -ElevatorSelectionStrategy selectionStrategy
        -List~ElevatorController~ controllers
        +requestElevator(int floor, Direction direction) int
        +selectFloor(int elevatorId, int floor)
        +step()
        +runUntilIdle()
        +startMaintenance(int elevatorId)
        +endMaintenance(int elevatorId)
        -findController(int elevatorId) ElevatorController
        -checkFloorExists(int floor)
    }

    class ElevatorController {
        -Elevator elevator
        -ElevatorMovementStrategy movementStrategy
        -Set~Integer~ upStops
        -Set~Integer~ downStops
        +addRequest(ElevatorRequest request)
        +step()
        +hasPendingStops() boolean
        +startMaintenance()
        +endMaintenance()
        +getElevator() Elevator
        -startTowards(int floor)
        -shouldStopHere() boolean
        -shouldKeepGoing() boolean
        -stopAtCurrentFloor()
        -moveOneFloor()
        -turnAround()
    }

    class ElevatorSelectionStrategy {
        <<interface>>
        +select(List~ElevatorController~ controllers, ElevatorRequest request) ElevatorController
    }

    class NearestElevatorStrategy {
        +select(List~ElevatorController~ controllers, ElevatorRequest request) ElevatorController
        -isFreeOrComing(Elevator elevator, ElevatorRequest request) boolean
        -findNearest(List~ElevatorController~ controllers, int floor) ElevatorController
    }

    class ElevatorMovementStrategy {
        <<interface>>
        +shouldKeepGoing(Direction direction, int currentFloor, Set~Integer~ pendingStops) boolean
    }

    class LookMovementStrategy {
        +shouldKeepGoing(Direction direction, int currentFloor, Set~Integer~ pendingStops) boolean
    }

    class ScanMovementStrategy {
        -int lowestFloor
        -int highestFloor
        +shouldKeepGoing(Direction direction, int currentFloor, Set~Integer~ pendingStops) boolean
    }

    class ElevatorSystemMain {
        +main(String[] args)$
    }

    class Direction {
        <<enumeration>>
        UP
        DOWN
        IDLE
    }

    class ElevatorStatus {
        <<enumeration>>
        IDLE
        MOVING
        STOPPED
        MAINTENANCE
    }

    class DoorStatus {
        <<enumeration>>
        OPEN
        CLOSED
    }

    class RequestType {
        <<enumeration>>
        EXTERNAL
        INTERNAL
    }

    Building "1" *-- "1..*" Floor : has
    Building "1" o-- "1..*" Elevator : has
    Elevator "1" *-- "1" Door : has

    ElevatorScheduler "1" --> "1" Building : works on
    ElevatorScheduler "1" *-- "1..*" ElevatorController : creates one per elevator
    ElevatorScheduler "1" --> "1" ElevatorSelectionStrategy : which elevator?
    ElevatorScheduler ..> ElevatorRequest : creates

    ElevatorController "1" --> "1" Elevator : drives
    ElevatorController "1" --> "1" ElevatorMovementStrategy : when to turn?
    ElevatorController ..> ElevatorRequest : receives

    NearestElevatorStrategy ..|> ElevatorSelectionStrategy
    LookMovementStrategy ..|> ElevatorMovementStrategy
    ScanMovementStrategy ..|> ElevatorMovementStrategy
    ElevatorSelectionStrategy ..> ElevatorController : returns one

    ElevatorSystemMain ..> ElevatorScheduler : uses
    ElevatorSystemMain ..> Building : builds

    Elevator --> Direction
    Elevator --> ElevatorStatus
    Door --> DoorStatus
    ElevatorRequest --> Direction
    ElevatorRequest --> RequestType
```

## 3. Sequence: hall button (someone on floor 3 presses UP)

Only the request is recorded here. Nothing moves yet.

```mermaid
sequenceDiagram
    autonumber
    actor P as Person on floor 3
    participant S as ElevatorScheduler
    participant B as Building
    participant N as NearestElevatorStrategy
    participant C as ElevatorController (chosen)
    participant E as Elevator

    P->>S: requestElevator(3, UP)
    S->>B: hasFloor(3)
    B-->>S: true
    S->>S: new ElevatorRequest(3, UP) as EXTERNAL
    S->>N: select(controllers, request)
    Note over N: skip MAINTENANCE lifts<br/>prefer idle or coming this way<br/>take the nearest
    N-->>S: controller of elevator 1
    S->>C: addRequest(request)
    C->>C: upStops.add(3)
    opt elevator was IDLE
        C->>E: setDirection(UP)
    end
    S-->>P: elevator id 1
    Note over P,E: Nothing has moved yet
```

## 4. Sequence: floor button inside the elevator (someone presses 8)

```mermaid
sequenceDiagram
    autonumber
    actor P as Person in elevator 1
    participant S as ElevatorScheduler
    participant C as ElevatorController 1
    participant E as Elevator 1

    P->>S: selectFloor(1, 8)
    S->>S: checkFloorExists(8)
    S->>S: findController(1)
    S->>C: addRequest(new ElevatorRequest(8)) as INTERNAL
    C->>E: getCurrentFloor() is 3
    Note over C: 8 is above 3, so upStops.add(8)
    opt elevator was IDLE
        C->>E: setDirection(UP)
    end
```

## 5. Sequence: time passes (runUntilIdle calls step again and again)

```mermaid
sequenceDiagram
    autonumber
    participant X as Caller
    participant S as ElevatorScheduler
    participant C as ElevatorController
    participant M as MovementStrategy (LOOK or SCAN)
    participant E as Elevator
    participant D as Door

    X->>S: runUntilIdle()
    loop while any controller has pending stops
        S->>C: step()
        alt current floor is a stop for the current direction
            C->>C: remove the floor from the stop set
            C->>E: setStatus(STOPPED)
            C->>D: open()
            C->>D: close()
            opt no stops left
                C->>E: setDirection(IDLE)
                C->>E: setStatus(IDLE)
            end
        else not a stop here
            C->>M: shouldKeepGoing(direction, floor, pendingStops)
            alt true
                C->>E: setStatus(MOVING)
                C->>E: setCurrentFloor(floor + 1 or floor - 1)
            else false
                C->>E: setDirection(opposite direction)
            end
        end
    end
```

## 6. Activity: what step() does

```mermaid
flowchart TD
    A([step called]) --> B{Under maintenance<br/>or no pending stops?}
    B -- yes --> Z([Do nothing])
    B -- no --> C{Is the current floor a stop<br/>for the current direction?}
    C -- yes --> D[Remove the floor from the stop set<br/>Status = STOPPED<br/>Door opens then closes]
    D --> E{Any stops left?}
    E -- no --> F[Direction = IDLE<br/>Status = IDLE]
    E -- yes --> G[Keep the direction]
    C -- no --> H{movementStrategy<br/>shouldKeepGoing?}
    H -- yes --> I[Status = MOVING<br/>Floor + 1 if UP, floor - 1 if DOWN]
    H -- no --> J[Turn around<br/>UP becomes DOWN, DOWN becomes UP]
```

## 7. Activity: where does a request go? (addRequest)

```mermaid
flowchart TD
    A([addRequest]) --> M{Elevator under maintenance?}
    M -- yes --> X([Throw exception])
    M -- no --> T{Request type}
    T -- EXTERNAL hall button --> H{Button direction}
    H -- UP --> U[upStops.add floor]
    H -- DOWN --> D[downStops.add floor]
    T -- INTERNAL button inside --> F{Floor compared with<br/>current floor}
    F -- above --> U
    F -- below --> D
    F -- same floor --> G{Elevator facing DOWN?}
    G -- yes --> D
    G -- no --> U
    U --> I{Elevator IDLE?}
    D --> I
    I -- yes --> S[Set direction towards the floor<br/>same floor: UP if in upStops, else DOWN]
    I -- no --> Z([Done])
    S --> Z
```

## 8. Activity: which elevator answers a hall call? (NearestElevatorStrategy)

```mermaid
flowchart TD
    A([select]) --> B[Drop elevators under MAINTENANCE]
    B --> G{Any working elevator left?}
    G -- no --> H([Return null, scheduler throws<br/>No elevator is in service])
    G -- yes --> C[Keep the ones that are IDLE,<br/>or going the same way and not past the floor]
    C --> D{Any kept?}
    D -- yes --> E([Return the nearest of the kept ones])
    D -- no --> F([Return the nearest working elevator])
```

## 9. State: ElevatorStatus

```mermaid
stateDiagram-v2
    [*] --> IDLE
    IDLE --> MOVING : first stop is on another floor
    IDLE --> IDLE : only request is on this floor<br/>door opens and closes
    MOVING --> STOPPED : arrives at a stop, more stops remain
    MOVING --> IDLE : arrives at the last stop
    STOPPED --> MOVING : leaves for the next stop
    STOPPED --> IDLE : last stop served
    IDLE --> MAINTENANCE : startMaintenance (no pending stops)
    MAINTENANCE --> IDLE : endMaintenance
```

## 10. State: Direction

```mermaid
stateDiagram-v2
    [*] --> IDLE
    IDLE --> UP : first request is above
    IDLE --> DOWN : first request is below
    UP --> DOWN : nothing more upwards, turn around
    DOWN --> UP : nothing more downwards, turn around
    UP --> IDLE : last stop served
    DOWN --> IDLE : last stop served
```

## 11. LOOK versus SCAN (elevator on floor 3, stops at 6 and 1, floors 0 to 9)

LOOK turns at 6 because nothing is above it. SCAN goes on to floor 9 first.

```mermaid
flowchart LR
    subgraph LOOK[LOOK: 8 floors travelled]
        direction LR
        L3((3)) --> L6((6 stop)) --> L1((1 stop))
    end
    subgraph SCAN[SCAN: 14 floors travelled]
        direction LR
        S3((3)) --> S6((6 stop)) --> S9((9 end)) --> S1((1 stop))
    end
```

## 12. Design patterns used

Two Strategy pairs and a Facade do the real work. Everything else is plain classes on purpose.

| Pattern | Where in the code | Why it is there |
|---|---|---|
| **Strategy (which elevator)** | `ElevatorSelectionStrategy` with `NearestElevatorStrategy` | Decides which elevator answers a hall call. Swap in least-busy or zoned selection without touching the scheduler. |
| **Strategy (when to turn)** | `ElevatorMovementStrategy` with `LookMovementStrategy` and `ScanMovementStrategy` | Decides whether a moving elevator goes one more floor or turns around. LOOK and SCAN are chosen in `ElevatorSystemMain`. |
| **Facade** | `ElevatorScheduler` | Single entry for hall buttons, floor buttons, `step()` and `runUntilIdle()`. Callers never touch the controllers. |
| **Controller (one per elevator)** | `ElevatorController` | Owns the up-stops and down-stops of ONE elevator and moves it. This is the GRASP Controller idea, not a GoF pattern. |
| **Dependency injection** | Both strategies are passed in through constructors | The behaviour is chosen at start-up, so the classes are easy to test and to change. |

How the pieces connect:

```mermaid
classDiagram
    direction LR
    class ElevatorScheduler {
        <<facade>>
    }
    class ElevatorController
    class ElevatorSelectionStrategy {
        <<interface>>
    }
    class NearestElevatorStrategy
    class ElevatorMovementStrategy {
        <<interface>>
    }
    class LookMovementStrategy
    class ScanMovementStrategy
    ElevatorScheduler --> ElevatorSelectionStrategy : which elevator
    ElevatorSelectionStrategy <|.. NearestElevatorStrategy
    ElevatorScheduler --> ElevatorController : one per elevator
    ElevatorController --> ElevatorMovementStrategy : when to turn
    ElevatorMovementStrategy <|.. LookMovementStrategy
    ElevatorMovementStrategy <|.. ScanMovementStrategy
```

**Deliberately not used:**

- **State pattern as classes:** `ElevatorStatus` and `Direction` are enums with simple checks. Three or four states do not justify one class per state. Move to the State pattern only if each state gets its own large behaviour.
- **Singleton:** there are several elevators and the building is passed in.
- **Observer:** nobody needs to be told yet. A floor display or an alarm would be the first observer.
- **Command:** `ElevatorRequest` is plain data. It would become a Command only if you needed undo or queued actions.
- **Factory:** the demo builds elevators and floors directly.
