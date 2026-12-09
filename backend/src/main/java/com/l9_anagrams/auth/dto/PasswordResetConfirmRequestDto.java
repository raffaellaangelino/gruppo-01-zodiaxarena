package com.l9_anagrams.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param token il token in chiaro ricevuto nel link dell'email */
public record PasswordResetConfirmRequestDto(
		@NotBlank String token,
		@NotBlank @Size(min = 8, max = 72) String newPassword) {
}
