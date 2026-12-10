package LLD_CaseStudies.BookMyShowNew.models;

import lombok.Value;

/**
 * In simple words: the customer. We need the email and phone to send messages.
 */
@Value
public class User {
    String userId;
    String name;
    String email;
    String phone;
}
