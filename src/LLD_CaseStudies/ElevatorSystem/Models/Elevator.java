package LLD_CaseStudies.ElevatorSystem.Models;

import LLD_CaseStudies.ElevatorSystem.Enums.Direction;
import LLD_CaseStudies.ElevatorSystem.Enums.ElevatorStatus;

/** The lift car itself: only its current state. ElevatorController decides how it moves. */
public class Elevator {
    private final int id;
    private final Door door = new Door();
    private int currentFloor;
    private Direction direction = Direction.IDLE;
    private ElevatorStatus status = ElevatorStatus.IDLE;

    public Elevator(int id, int currentFloor) {
        this.id = id;
        this.currentFloor = currentFloor;
    }

    public int getId() {
        return id;
    }

    public Door getDoor() {
        return door;
    }

    public int getCurrentFloor() {
        return currentFloor;
    }

    public void setCurrentFloor(int currentFloor) {
        this.currentFloor = currentFloor;
    }

    public Direction getDirection() {
        return direction;
    }

    public void setDirection(Direction direction) {
        this.direction = direction;
    }

    public ElevatorStatus getStatus() {
        return status;
    }

    public void setStatus(ElevatorStatus status) {
        this.status = status;
    }
}
