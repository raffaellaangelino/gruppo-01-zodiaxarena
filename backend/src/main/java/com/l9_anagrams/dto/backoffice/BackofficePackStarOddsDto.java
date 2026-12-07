package com.l9_anagrams.dto.backoffice;

import java.math.BigDecimal;

import com.l9_anagrams.enums.CardRarity;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/** @param probability con 4 decimali; le probabilità di un pacchetto sommano a 1 */
public record BackofficePackStarOddsDto(
        @NotNull CardRarity rarity,
        @NotNull @DecimalMin("0.0000") @DecimalMax("1.0000") @Digits(integer = 1, fraction = 4) BigDecimal probability) {
}
