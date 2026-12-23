package com.tenpearls.contactmanagement.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger / OpenAPI metadata. UI is served at /swagger-ui.html; its Authorize button takes the
 * accessToken returned by register or login.
 */
@Configuration
public class OpenApiConfig {

    /** Name of the security scheme; put it in {@code @SecurityRequirement} on protected controllers. */
    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI contactManagementOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Contact Management API")
                        .description("REST API for managing users and their contacts")
                        .version("v1"))
                .components(new Components().addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
