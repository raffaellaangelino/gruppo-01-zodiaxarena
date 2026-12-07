package com.l9_anagrams.dto.backoffice;

import java.time.Instant;
import java.util.List;

import com.l9_anagrams.enums.PackPurchaseLimit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Sostituisce tutti i dati del pacchetto, slot e probabilità compresi: stessa forma della creazione. */
public record BackofficePackUpdateDto(
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 40) String name,
        @Size(max = 120) String role,
        @NotNull @Positive Integer price,
        @NotNull PackPurchaseLimit purchaseLimit,
        Instant releasedAt,
        @NotNull Boolean active,
        @NotNull @PositiveOrZero Integer sortOrder,
        @NotNull @Size(min = 1) List<@Valid BackofficePackSlotDto> slots,
        @NotNull List<@Valid BackofficePackStarOddsDto> starOdds) {
}
