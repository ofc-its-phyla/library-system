package et.tvti.library.user.dto;

/** Access token goes in the body (kept in memory by the frontend); refresh token is a cookie. */
public record LoginResponse(
    String accessToken, String tokenType, long expiresIn, UserResponse user) {}
