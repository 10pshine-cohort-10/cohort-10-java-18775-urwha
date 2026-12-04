package com.tenpearls.contactmanagement.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger / OpenAPI metadata. UI is served at /swagger-ui.html.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI contactManagementOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Contact Management API")
                        .description("REST API for managing users and their contacts")
                        .version("v1"));
    }
}
