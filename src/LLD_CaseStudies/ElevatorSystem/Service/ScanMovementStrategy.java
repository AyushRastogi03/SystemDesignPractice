package LLD_CaseStudies.ElevatorSystem.Service;

import LLD_CaseStudies.ElevatorSystem.Enums.Direction;

import java.util.Set;

/** SCAN: keep going until the top or bottom floor of the building. */
public class ScanMovementStrategy implements ElevatorMovementStrategy {
    private int lowestFloor;
    private int highestFloor;

    public ScanMovementStrategy(int lowestFloor, int highestFloor) {
        this.lowestFloor = lowestFloor;
        this.highestFloor = highestFloor;
    }

    @Override
    public boolean shouldKeepGoing(Direction direction, int currentFloor, Set<Integer> pendingStops) {
        if (direction == Direction.UP) {
            return currentFloor < highestFloor;
        }
        return currentFloor > lowestFloor;
    }
}
