package com.l9_anagrams.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** @param password password attuale, per confermare il cambio */
public record EmailChangeRequestDto(
		@Email @NotBlank String email,
		@NotBlank String password) {
}
