package com.l9_anagrams.auth.dto;

import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.enums.God;

import io.swagger.v3.oas.annotations.media.Schema;

public record RegistrationResponseDto(
		@Schema(description = "Access token JWT. Deprecated: use the za_access HttpOnly cookie instead.", deprecated = true) String token,
		@Schema(description = "Access token validity in seconds", example = "900") long expiresIn,
		@Schema(description = "True if the user can use the backoffice (ADMIN role); always false for a new player account", example = "false") boolean admin,
		PlayerResponseDto player,
		God proposedFaction) {
}
