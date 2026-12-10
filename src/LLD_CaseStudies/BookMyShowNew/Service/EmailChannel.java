package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.models.User;

/**
 * In simple words: sends the message by email.
 */
public class EmailChannel implements NotificationChannel {
    /**
     * What: prints the message as if it were emailed.
     * Why:  stands in for a real email provider.
     */
    @Override
    public void send(User user, String message) {
        System.out.println("    [EMAIL " + user.getEmail() + "] " + message);
    }
}
