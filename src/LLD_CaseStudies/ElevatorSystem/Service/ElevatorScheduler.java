package LLD_CaseStudies.ElevatorSystem.Service;

import LLD_CaseStudies.ElevatorSystem.Enums.Direction;
import LLD_CaseStudies.ElevatorSystem.Models.Building;
import LLD_CaseStudies.ElevatorSystem.Models.Elevator;
import LLD_CaseStudies.ElevatorSystem.Models.ElevatorRequest;

import java.util.ArrayList;
import java.util.List;

/** Receives every button press and passes it to the right elevator's controller. */
public class ElevatorScheduler {
    private Building building;
    private ElevatorSelectionStrategy selectionStrategy;
    private List<ElevatorController> controllers = new ArrayList<>();

    public ElevatorScheduler(Building building, ElevatorSelectionStrategy selectionStrategy,
                             ElevatorMovementStrategy movementStrategy) {
        this.building = building;
        this.selectionStrategy = selectionStrategy;

        // One controller for each elevator.
        for (Elevator elevator : building.getElevators()) {
            controllers.add(new ElevatorController(elevator, movementStrategy));
        }
    }

    /** Hall button pressed on a floor. Returns the id of the elevator that will come. */
    public int requestElevator(int floor, Direction direction) {
        checkFloorExists(floor);
        ElevatorRequest request = new ElevatorRequest(floor, direction);

        ElevatorController chosen = selectionStrategy.select(controllers, request);
        if (chosen == null) {
            throw new IllegalStateException("No elevator is in service");
        }

        chosen.addRequest(request);
        return chosen.getElevator().getId();
    }

    /** Floor button pressed inside an elevator. */
    public void selectFloor(int elevatorId, int floor) {
        checkFloorExists(floor);
        findController(elevatorId).addRequest(new ElevatorRequest(floor));
    }

    /** Every elevator does one step. */
    public void step() {
        for (ElevatorController controller : controllers) {
            controller.step();
        }
    }

    /** Keep stepping until no elevator has anything left to do. */
    public void runUntilIdle() {
        while (hasPendingStops()) {
            step();
        }
    }

    public void startMaintenance(int elevatorId) {
        findController(elevatorId).startMaintenance();
    }

    public void endMaintenance(int elevatorId) {
        findController(elevatorId).endMaintenance();
    }

    private boolean hasPendingStops() {
        for (ElevatorController controller : controllers) {
            if (controller.hasPendingStops()) {
                return true;
            }
        }
        return false;
    }

    private ElevatorController findController(int elevatorId) {
        for (ElevatorController controller : controllers) {
            if (controller.getElevator().getId() == elevatorId) {
                return controller;
            }
        }
        throw new IllegalArgumentException("Unknown elevator " + elevatorId);
    }

    private void checkFloorExists(int floor) {
        if (!building.hasFloor(floor)) {
            throw new IllegalArgumentException("Floor " + floor + " does not exist");
        }
    }
}
