package LLD_CaseStudies.ElevatorSystem.Enums;

/**
 * What the lift is doing: IDLE = nothing to do, MOVING = between floors,
 * STOPPED = serving a floor with more stops left, MAINTENANCE = out of service.
 */
public enum ElevatorStatus {
    IDLE, MOVING, STOPPED, MAINTENANCE
}
