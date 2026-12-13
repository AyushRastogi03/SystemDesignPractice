package LLD_CaseStudies.ElevatorSystem.Models;

import LLD_CaseStudies.ElevatorSystem.Enums.Direction;
import LLD_CaseStudies.ElevatorSystem.Enums.RequestType;

/** One button press. */
public class ElevatorRequest {
    private int floor;
    private Direction direction;
    private RequestType type;

    /** Hall button: someone on a floor presses UP or DOWN. */
    public ElevatorRequest(int floor, Direction direction) {
        if (direction == Direction.IDLE) {
            throw new IllegalArgumentException("A hall button is either UP or DOWN");
        }
        this.floor = floor;
        this.direction = direction;
        this.type = RequestType.EXTERNAL;
    }

    /** Button inside the elevator: someone presses a floor number. */
    public ElevatorRequest(int floor) {
        this.floor = floor;
        this.direction = Direction.IDLE;
        this.type = RequestType.INTERNAL;
    }

    public int getFloor() {
        return floor;
    }

    public Direction getDirection() {
        return direction;
    }

    public RequestType getType() {
        return type;
    }
}
