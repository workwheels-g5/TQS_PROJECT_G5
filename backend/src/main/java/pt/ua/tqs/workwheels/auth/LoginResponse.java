package pt.ua.tqs.workwheels.auth;

/** The session token (a signed JWT) the client sends on later requests. */
public record LoginResponse(String token) {
}
