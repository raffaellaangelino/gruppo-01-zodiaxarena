package com.l9_anagrams.dto.backoffice;

import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.House;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BackofficeCardUpdateDto(
        @NotNull CardType type,
        House house,
        @NotNull Long signId,
        Long planetId,
        @NotBlank String imgId,
        // Numero editoriale (es. "005"); null = resta quello attuale. Il codice lo calcola il server
        @Size(max = 10) String number) {
}
