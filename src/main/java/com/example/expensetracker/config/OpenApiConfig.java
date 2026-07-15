package com.example.expensetracker.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Describes the API for the docs page (Swagger UI at /swagger-ui.html).
 *
 * springdoc discovers the endpoints automatically by scanning our controllers;
 * this class only adds what it can't guess:
 *   - the title/description shown at the top of the page
 *   - the fact that we use JWT bearer tokens, which puts an "Authorize" button
 *     on the page so you can paste a token once and try protected endpoints.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI expenseTrackerOpenAPI() {
        String scheme = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("Expense Tracker API")
                        .description("""
                                Expense-approval REST API. Register or log in to get a JWT, \
                                click "Authorize" and paste the token, then try any endpoint. \
                                Managers can approve/reject; employees submit and list their own expenses.""")
                        .version("1.0"))
                // Declare how auth works (JWT in the Authorization: Bearer header)...
                .components(new Components().addSecuritySchemes(scheme,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                // ...and apply it to all endpoints by default (the public auth/health
                // ones still work without a token; this just marks the padlocks in the UI).
                .addSecurityItem(new SecurityRequirement().addList(scheme));
    }
}
