package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.BookingEvent;
import LLD_CaseStudies.BookMyShowNew.models.Booking;

/**
 * In simple words: anyone who wants to be told about bookings.
 * Observer pattern: the booking flow publishes events and does not know who listens.
 */
public interface BookingObserver {

    /**
     * What: called when something happens to a booking.
     * Why:  lets us add new reactions without editing BookingService.
     */
    void onEvent(BookingEvent event, Booking booking);
}
