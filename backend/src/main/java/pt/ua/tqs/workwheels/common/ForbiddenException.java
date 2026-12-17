package pt.ua.tqs.workwheels.common;

/** The caller is logged in but may not touch this resource, e.g. the trip of another employee (HTTP 403). */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
