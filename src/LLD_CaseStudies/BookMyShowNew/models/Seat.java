package LLD_CaseStudies.BookMyShowNew.models;

import LLD_CaseStudies.BookMyShowNew.Enums.SeatCategory;
import lombok.Value;

/**
 * In simple words: the actual chair, e.g. A1. It never changes.
 * It does not say whether it is free, because that differs for every show (see ShowSeat).
 */
@Value
public class Seat {
    String seatId;
    String seatNumber;
    SeatCategory category;
}
