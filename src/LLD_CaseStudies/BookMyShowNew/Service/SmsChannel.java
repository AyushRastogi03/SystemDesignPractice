package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.models.User;

/**
 * In simple words: sends the message by SMS.
 */
public class SmsChannel implements NotificationChannel {
    /**
     * What: prints the message as if it were texted.
     * Why:  stands in for a real SMS provider.
     */
    @Override
    public void send(User user, String message) {
        System.out.println("    [SMS " + user.getPhone() + "] " + message);
    }
}
