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

public record BackofficePackCreateDto(
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 40) String name,
        @Size(max = 120) String role,
        @Positive int price,
        @NotNull PackPurchaseLimit purchaseLimit,
        Instant releasedAt,
        boolean active,
        @PositiveOrZero int sortOrder,
        @NotNull @Size(min = 1) List<@Valid BackofficePackSlotDto> slots,
        @NotNull List<@Valid BackofficePackStarOddsDto> starOdds) {
}
