package LLD_CaseStudies.ElevatorSystem.Models;

import LLD_CaseStudies.ElevatorSystem.Enums.DoorStatus;

public class Door {
    private DoorStatus status = DoorStatus.CLOSED;

    public void open() {
        status = DoorStatus.OPEN;
    }

    public void close() {
        status = DoorStatus.CLOSED;
    }

    public DoorStatus getStatus() {
        return status;
    }
}
