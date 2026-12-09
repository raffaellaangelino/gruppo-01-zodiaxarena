package com.l9_anagrams.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Stesse regole della registrazione: 3-16 tra lettere, numeri e underscore. */
public record NicknameChangeRequestDto(
		@NotBlank @Pattern(regexp = "^[A-Za-z0-9_]{3,16}$") String nickName) {
}
