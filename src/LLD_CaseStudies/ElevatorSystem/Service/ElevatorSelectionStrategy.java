package LLD_CaseStudies.ElevatorSystem.Service;

import LLD_CaseStudies.ElevatorSystem.Models.ElevatorRequest;

import java.util.List;

/** Decides WHICH elevator answers a hall button. */
public interface ElevatorSelectionStrategy {
    /** Returns null if no elevator is working. */
    ElevatorController select(List<ElevatorController> controllers, ElevatorRequest request);
}
