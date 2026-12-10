package LLD_CaseStudies.BookMyShowNew.models;

import lombok.Value;

import java.util.List;

/**
 * In simple words: one hall inside the theatre, with its fixed chairs.
 * It holds physical seats only. The same hall runs many shows in a day.
 */
@Value
public class Screen {
    String screenId;
    String name;
    List<Seat> seats;
}
