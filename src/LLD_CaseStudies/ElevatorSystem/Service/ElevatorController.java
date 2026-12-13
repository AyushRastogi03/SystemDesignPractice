package LLD_CaseStudies.ElevatorSystem.Service;

import LLD_CaseStudies.ElevatorSystem.Enums.Direction;
import LLD_CaseStudies.ElevatorSystem.Enums.ElevatorStatus;
import LLD_CaseStudies.ElevatorSystem.Enums.RequestType;
import LLD_CaseStudies.ElevatorSystem.Models.Elevator;
import LLD_CaseStudies.ElevatorSystem.Models.ElevatorRequest;

import java.util.HashSet;
import java.util.Set;

/** Controls ONE elevator: remembers where it has to stop and moves it. */
public class ElevatorController {
    private Elevator elevator;
    private ElevatorMovementStrategy movementStrategy;

    // Floors where we stop while going UP, and floors where we stop while going DOWN.
    private Set<Integer> upStops = new HashSet<>();
    private Set<Integer> downStops = new HashSet<>();

    public ElevatorController(Elevator elevator, ElevatorMovementStrategy movementStrategy) {
        this.elevator = elevator;
        this.movementStrategy = movementStrategy;
    }

    public Elevator getElevator() {
        return elevator;
    }

    public boolean hasPendingStops() {
        return !upStops.isEmpty() || !downStops.isEmpty();
    }

    /** A button was pressed: remember the floor. */
    public void addRequest(ElevatorRequest request) {
        if (elevator.getStatus() == ElevatorStatus.MAINTENANCE) {
            throw new IllegalStateException("Elevator " + elevator.getId() + " is under maintenance");
        }

        int floor = request.getFloor();
        int currentFloor = elevator.getCurrentFloor();

        if (request.getType() == RequestType.EXTERNAL) {
            // Hall button: the person told us which way they want to go.
            if (request.getDirection() == Direction.UP) {
                upStops.add(floor);
            } else {
                downStops.add(floor);
            }
        } else {
            // Button inside the elevator: compare with where we are now.
            if (floor > currentFloor) {
                upStops.add(floor);
            } else if (floor < currentFloor) {
                downStops.add(floor);
            } else if (elevator.getDirection() == Direction.DOWN) {
                downStops.add(floor);
            } else {
                upStops.add(floor);
            }
        }

        if (elevator.getDirection() == Direction.IDLE) {
            startTowards(floor);
        }
    }

    /**
     * One unit of time. The elevator does exactly one of three things:
     * stop here, move one floor, or turn around.
     */
    public void step() {
        if (elevator.getStatus() == ElevatorStatus.MAINTENANCE || !hasPendingStops()) {
            return;
        }

        if (shouldStopHere()) {
            stopAtCurrentFloor();
        } else if (shouldKeepGoing()) {
            moveOneFloor();
        } else {
            turnAround();
        }
    }

    public void startMaintenance() {
        if (hasPendingStops()) {
            throw new IllegalStateException("Finish pending stops before maintenance");
        }
        elevator.setStatus(ElevatorStatus.MAINTENANCE);
    }

    public void endMaintenance() {
        if (elevator.getStatus() == ElevatorStatus.MAINTENANCE) {
            elevator.setStatus(ElevatorStatus.IDLE);
        }
    }

    // An idle elevator picks its first direction.
    private void startTowards(int floor) {
        if (floor > elevator.getCurrentFloor()) {
            elevator.setDirection(Direction.UP);
        } else if (floor < elevator.getCurrentFloor()) {
            elevator.setDirection(Direction.DOWN);
        } else if (upStops.contains(floor)) {
            elevator.setDirection(Direction.UP);
        } else {
            elevator.setDirection(Direction.DOWN);
        }
    }

    private boolean shouldStopHere() {
        if (elevator.getDirection() == Direction.UP) {
            return upStops.contains(elevator.getCurrentFloor());
        }
        return downStops.contains(elevator.getCurrentFloor());
    }

    private boolean shouldKeepGoing() {
        Set<Integer> allStops = new HashSet<>(upStops);
        allStops.addAll(downStops);
        return movementStrategy.shouldKeepGoing(elevator.getDirection(), elevator.getCurrentFloor(), allStops);
    }

    private void stopAtCurrentFloor() {
        int currentFloor = elevator.getCurrentFloor();
        if (elevator.getDirection() == Direction.UP) {
            upStops.remove(currentFloor);
        } else {
            downStops.remove(currentFloor);
        }

        elevator.setStatus(ElevatorStatus.STOPPED);
        elevator.getDoor().open();
        System.out.println("Elevator " + elevator.getId() + " STOPS at floor " + currentFloor
                + " (door opens, then closes)");
        elevator.getDoor().close();

        if (!hasPendingStops()) {
            elevator.setDirection(Direction.IDLE);
            elevator.setStatus(ElevatorStatus.IDLE);
        }
    }

    private void moveOneFloor() {
        elevator.setStatus(ElevatorStatus.MOVING);
        if (elevator.getDirection() == Direction.UP) {
            elevator.setCurrentFloor(elevator.getCurrentFloor() + 1);
        } else {
            elevator.setCurrentFloor(elevator.getCurrentFloor() - 1);
        }
        System.out.println("Elevator " + elevator.getId() + " " + elevator.getDirection()
                + " -> floor " + elevator.getCurrentFloor());
    }

    private void turnAround() {
        if (elevator.getDirection() == Direction.UP) {
            elevator.setDirection(Direction.DOWN);
        } else {
            elevator.setDirection(Direction.UP);
        }
    }
}
