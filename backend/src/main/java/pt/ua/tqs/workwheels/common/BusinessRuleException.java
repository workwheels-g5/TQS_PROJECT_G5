package pt.ua.tqs.workwheels.common;

/** A business rule rejects the request (HTTP 409); the message is the reason shown to the user. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String reason) {
        super(reason);
    }
}
