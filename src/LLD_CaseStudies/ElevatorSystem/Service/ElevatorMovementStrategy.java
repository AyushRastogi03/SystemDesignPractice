package LLD_CaseStudies.ElevatorSystem.Service;

import LLD_CaseStudies.ElevatorSystem.Enums.Direction;

import java.util.Set;

/** Decides when a moving elevator should turn around. */
public interface ElevatorMovementStrategy {
    /** true = go one more floor the same way, false = turn around. */
    boolean shouldKeepGoing(Direction direction, int currentFloor, Set<Integer> pendingStops);
}
