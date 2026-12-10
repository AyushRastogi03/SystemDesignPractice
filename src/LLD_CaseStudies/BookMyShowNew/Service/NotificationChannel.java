package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.models.User;

/**
 * In simple words: one way of reaching the user (email, SMS and so on).
 */
public interface NotificationChannel {

    /**
     * What: delivers a message to a user.
     * Why:  every channel is used the same way.
     */
    void send(User user, String message);
}
