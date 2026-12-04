package com.portfolio.helpdesk.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger setup. Adds the "Authorize" button where you paste the JWT from /api/auth/login;
 * after that, Swagger sends "Authorization: Bearer ..." on every request.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Helpdesk API", version = "v1", description = "Ticket management REST API"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
