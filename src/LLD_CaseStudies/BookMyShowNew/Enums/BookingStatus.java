package LLD_CaseStudies.BookMyShowNew.Enums;

/**
 * State of an order: PENDING = not paid yet, CONFIRMED = ticket issued,
 * CANCELLED = returned by the user, EXPIRED = ran out of time, FAILED = payment declined.
 */
public enum BookingStatus {
    PENDING, CONFIRMED, CANCELLED, EXPIRED, FAILED
}
