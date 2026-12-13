package LLD_CaseStudies.ElevatorSystem.Service;

import LLD_CaseStudies.ElevatorSystem.Enums.Direction;

import java.util.Set;

/** LOOK: keep going only if some requested floor is still ahead. */
public class LookMovementStrategy implements ElevatorMovementStrategy {

    @Override
    public boolean shouldKeepGoing(Direction direction, int currentFloor, Set<Integer> pendingStops) {
        for (int floor : pendingStops) {
            if (direction == Direction.UP && floor > currentFloor) {
                return true;
            }
            if (direction == Direction.DOWN && floor < currentFloor) {
                return true;
            }
        }
        return false;
    }
}
