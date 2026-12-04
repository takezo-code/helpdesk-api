package com.portfolio.helpdesk.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * JWT settings read from application.yml ("app.jwt.*").
 *
 * @param secret     key used to sign tokens; must have at least 32 characters (256 bits) for HS256
 * @param expiration how long a token is valid (e.g. "2h")
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Duration expiration) {
}
