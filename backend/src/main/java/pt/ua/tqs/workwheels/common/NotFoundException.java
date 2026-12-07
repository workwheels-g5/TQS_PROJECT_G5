package pt.ua.tqs.workwheels.common;

/** A resource referenced by the request does not exist (HTTP 404). */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
