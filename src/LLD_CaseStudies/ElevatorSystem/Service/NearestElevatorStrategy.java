package LLD_CaseStudies.ElevatorSystem.Service;

import LLD_CaseStudies.ElevatorSystem.Enums.Direction;
import LLD_CaseStudies.ElevatorSystem.Enums.ElevatorStatus;
import LLD_CaseStudies.ElevatorSystem.Models.Elevator;
import LLD_CaseStudies.ElevatorSystem.Models.ElevatorRequest;

import java.util.ArrayList;
import java.util.List;

/**
 * First choice: the nearest elevator that is free or already coming this way.
 * Otherwise: the nearest working elevator.
 */
public class NearestElevatorStrategy implements ElevatorSelectionStrategy {

    @Override
    public ElevatorController select(List<ElevatorController> controllers, ElevatorRequest request) {
        List<ElevatorController> working = new ArrayList<>();
        List<ElevatorController> freeOrComing = new ArrayList<>();

        for (ElevatorController controller : controllers) {
            Elevator elevator = controller.getElevator();
            if (elevator.getStatus() == ElevatorStatus.MAINTENANCE) {
                continue;
            }
            working.add(controller);
            if (isFreeOrComing(elevator, request)) {
                freeOrComing.add(controller);
            }
        }

        if (!freeOrComing.isEmpty()) {
            return findNearest(freeOrComing, request.getFloor());
        }
        return findNearest(working, request.getFloor());
    }

    private boolean isFreeOrComing(Elevator elevator, ElevatorRequest request) {
        if (elevator.getDirection() == Direction.IDLE) {
            return true;
        }
        if (elevator.getDirection() != request.getDirection()) {
            return false;
        }
        // Same direction: it is "coming" only if it has not passed the floor yet.
        if (elevator.getDirection() == Direction.UP) {
            return elevator.getCurrentFloor() <= request.getFloor();
        }
        return elevator.getCurrentFloor() >= request.getFloor();
    }

    private ElevatorController findNearest(List<ElevatorController> controllers, int floor) {
        ElevatorController nearest = null;
        int shortestDistance = Integer.MAX_VALUE;

        for (ElevatorController controller : controllers) {
            int distance = Math.abs(controller.getElevator().getCurrentFloor() - floor);
            if (distance < shortestDistance) {
                shortestDistance = distance;
                nearest = controller;
            }
        }
        return nearest;
    }
}
