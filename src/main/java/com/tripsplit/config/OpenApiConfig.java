package com.tripsplit.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "Bearer Authentication";

    @Value("${server.servlet.context-path:/api/v1}")
    private String contextPath;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("TripSplit API")
                        .description("""
                                RESTful API for TripSplit — Split expenses with friends effortlessly.
                                
                                ## Authentication
                                All endpoints except **Health** and **Authentication** require a Bearer JWT token.
                                Click the **Authorize** button above and paste your token to access secured endpoints.
                                
                                ## Features
                                * Create and manage groups with friends
                                * Track shared expenses with flexible split types (equal, exact, percentage, shares)
                                * Upload and store receipt images/PDFs for expenses
                                * Automatic balance calculation and smart settlement with minimum transactions
                                * Real-time activity history and notifications
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("TripSplit Team")
                                .email("support@tripsplit.com")
                                .url("https://tripsplit.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .externalDocs(new ExternalDocumentation()
                        .description("TripSplit GitHub Repository")
                        .url("https://github.com/tripsplit/tripsplit"))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080" + contextPath)
                                .description("Local development server"),
                        new Server()
                                .url("https://api.tripsplit.com" + contextPath)
                                .description("Production server")))
                .tags(List.of(
                        new Tag().name("Authentication").description("Authentication and user management endpoints"),
                        new Tag().name("Groups").description("Group management and activity history"),
                        new Tag().name("Expenses").description("Expense tracking, receipt uploads, and search/filter"),
                        new Tag().name("Settlements").description("Balance calculation and settlement execution"),
                        new Tag().name("Dashboard").description("Dashboard statistics and overview"),
                        new Tag().name("Notifications").description("Notification management"),
                        new Tag().name("Health").description("Application health check endpoints")))
                .addSecurityItem(new SecurityRequirement()
                        .addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("""
                                        Enter your **JWT token** to access secured endpoints.
                                        
                                        ### How to obtain a token
                                        Call the Authentication endpoints to sign in and receive a token.
                                        
                                        ### Token format
                                        Tokens follow the standard JWT format (header.payload.signature).
                                        They expire after 24 hours, after which you need to re-authenticate.
                                        """)));
    }
}
