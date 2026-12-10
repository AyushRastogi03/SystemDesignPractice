package LLD_CaseStudies.BookMyShowNew.Service;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * In simple words: a cleaner who walks round every few seconds, closing abandoned
 * orders and checking unanswered payments.
 */
public class MaintenanceScheduler implements AutoCloseable {
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();

    /**
     * What: starts a background job that repeats after every interval.
     * Why:  nobody presses a button when a user simply walks away.
     */
    public MaintenanceScheduler(BookingService bookingService, Duration every) {
        executor.scheduleWithFixedDelay(() -> {
            try {
                bookingService.expireStaleBookings();
                bookingService.reconcilePayments();
            } catch (RuntimeException exception) {
                // An uncaught exception would silently stop all later runs.
                System.err.println("Maintenance run failed: " + exception.getMessage());
            }
        }, every.toMillis(), every.toMillis(), TimeUnit.MILLISECONDS);
    }

    /**
     * What: stops the background job.
     * Why:  otherwise its thread keeps the program running.
     */
    @Override
    public void close() {
        executor.shutdownNow();
    }
}
