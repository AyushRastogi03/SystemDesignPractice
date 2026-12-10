package LLD_CaseStudies.BookMyShowNew.Service;

/**
 * In simple words: "Sorry, someone else got that seat."
 */
public class SeatUnavailableException extends RuntimeException {
    /**
     * What: creates the error with a message.
     * Why:  a separate type lets the caller treat a lost seat differently from a bug.
     */
    public SeatUnavailableException(String message) {
        super(message);
    }
}
