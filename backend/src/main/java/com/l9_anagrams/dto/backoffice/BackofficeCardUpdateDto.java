package com.l9_anagrams.dto.backoffice;

import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.House;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BackofficeCardUpdateDto(
        @NotNull CardType type,
        House house,
        @NotNull Long signId,
        Long planetId,
        @NotBlank String imgId) {
}
