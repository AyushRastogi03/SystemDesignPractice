package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.BookingEvent;
import LLD_CaseStudies.BookMyShowNew.models.Booking;

import java.util.List;
import java.util.stream.Collectors;

/**
 * In simple words: the messenger. Writes one message and sends it on every channel.
 */
public class NotificationService implements BookingObserver {
    private final List<NotificationChannel> channels;

    /**
     * What: receives the list of channels to use.
     * Why:  adding WhatsApp later only means adding it to this list.
     */
    public NotificationService(List<NotificationChannel> channels) {
        this.channels = List.copyOf(channels);
    }

    /**
     * What: builds the text (event, movie, time, seats, amount) and sends it.
     * Why:  the user must know the result. One broken channel does not stop the others.
     */
    @Override
    public void onEvent(BookingEvent event, Booking booking) {
        String seats = booking.getSeats().stream()
                .map(showSeat -> showSeat.getSeat().getSeatNumber())
                .collect(Collectors.joining(","));
        String message = event + ": " + booking.getShow().getMovie().getName()
                + " at " + booking.getShow().getStartTime()
                + ", seats " + seats + ", amount " + booking.getTotalAmount();
        for (NotificationChannel channel : channels) {
            try {
                channel.send(booking.getUser(), message);
            } catch (RuntimeException exception) {
                // A failed message must never undo or block a booking.
                System.err.println("Notification failed: " + exception.getMessage());
            }
        }
    }
}
