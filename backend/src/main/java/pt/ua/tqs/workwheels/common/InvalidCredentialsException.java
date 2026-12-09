package pt.ua.tqs.workwheels.common;

/** Login failed (HTTP 401). The message never says whether the email or the password was wrong. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("invalid email or password");
    }
}
