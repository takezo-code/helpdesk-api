package com.portfolio.helpdesk.dto;

/**
 * Returned after a successful login.
 *
 * @param token     the JWT; send it as "Authorization: Bearer &lt;token&gt;"
 * @param type      always "Bearer"
 * @param expiresIn seconds until the token expires
 */
public record TokenResponse(String token, String type, long expiresIn) {

    public static TokenResponse bearer(String token, long expiresIn) {
        return new TokenResponse(token, "Bearer", expiresIn);
    }
}
