package com.l9_anagrams.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

/** Documento OpenAPI e schema {@code bearerAuth} per il pulsante "Authorize" di Swagger UI. */
@Configuration
public class OpenApiConfig {

	/** Nome usato da {@code @SecurityRequirement(name = "bearerAuth")} nei controller. */
	public static final String BEARER_AUTH = "bearerAuth";

	@Bean
	public OpenAPI openAPI() {
		return new OpenAPI()
				.components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
						.type(SecurityScheme.Type.HTTP)
						.scheme("bearer")
						.bearerFormat("JWT")))
				.info(new Info()
						.title("Zodiax Backend")
						.version("1.0")
						.description("Zodiax Arena REST API. Authenticate player endpoints with a JWT bearer token. Endpoints under /api/backoffice/** require the ADMIN role. Card and pack backoffice deletion preserves historical references using inactive or retired state."))
				// Autenticazione Authorization: Bearer <jwt> (contratto §1):
				// abilita il pulsante "Authorize" in Swagger UI
				.components(new Components()
						.addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
								.type(SecurityScheme.Type.HTTP)
								.scheme("bearer")
								.bearerFormat("JWT")));
	}
}
