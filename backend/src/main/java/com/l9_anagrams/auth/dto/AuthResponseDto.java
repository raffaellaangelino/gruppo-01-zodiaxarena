package com.l9_anagrams.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Risposta di login, refresh e cambio di credenziali. Il token viaggia anche nel cookie HttpOnly {@code za_access}. */
public record AuthResponseDto(
		@Schema(description = "Access token JWT. Deprecated: use the za_access HttpOnly cookie instead.", deprecated = true) String token,
		@Schema(description = "Access token validity in seconds", example = "900") long expiresIn,
		@Schema(description = "True if the user can use the backoffice (ADMIN role). Only for showing the admin screens: "
				+ "the server checks the role on every request.", example = "false") boolean admin) {
}
