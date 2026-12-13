package LLD_CaseStudies.ElevatorSystem;

import LLD_CaseStudies.ElevatorSystem.Enums.Direction;
import LLD_CaseStudies.ElevatorSystem.Models.Building;
import LLD_CaseStudies.ElevatorSystem.Models.Elevator;
import LLD_CaseStudies.ElevatorSystem.Models.Floor;
import LLD_CaseStudies.ElevatorSystem.Service.ElevatorScheduler;
import LLD_CaseStudies.ElevatorSystem.Service.LookMovementStrategy;
import LLD_CaseStudies.ElevatorSystem.Service.NearestElevatorStrategy;

import java.util.ArrayList;
import java.util.List;

public class ElevatorSystemMain {
    public static void main(String[] args) {
        // 1. Floors 0 to 9
        List<Floor> floors = new ArrayList<>();
        for (int number = 0; number <= 9; number++) {
            floors.add(new Floor(number));
        }

        // 2. Two elevators: (id, starting floor)
        List<Elevator> elevators = new ArrayList<>();
        elevators.add(new Elevator(1, 0));
        elevators.add(new Elevator(2, 9));

        // 3. The building
        Building building = new Building(floors, elevators);

        // 4. The scheduler. For SCAN, use: new ScanMovementStrategy(0, 9)
        ElevatorScheduler scheduler = new ElevatorScheduler(
                building, new NearestElevatorStrategy(), new LookMovementStrategy());

        // 5. Someone on floor 3 wants to go up
        int elevatorId = scheduler.requestElevator(3, Direction.UP);
        System.out.println("Elevator " + elevatorId + " is coming to floor 3");
        scheduler.runUntilIdle();

        // 6. Inside the elevator, floors 8 and 1 are pressed
        scheduler.selectFloor(elevatorId, 8);
        scheduler.selectFloor(elevatorId, 1);
        scheduler.runUntilIdle();
    }
}
