package com.l9_anagrams.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Risposta di login e refresh. Il token viaggia anche nel cookie HttpOnly za_access.
 */
public record AuthResponseDto(
		@Schema(description = "Access token JWT. Deprecated: use the za_access HttpOnly cookie instead.", deprecated = true) String token,
		@Schema(description = "Access token validity in seconds", example = "900") long expiresIn) {
}
