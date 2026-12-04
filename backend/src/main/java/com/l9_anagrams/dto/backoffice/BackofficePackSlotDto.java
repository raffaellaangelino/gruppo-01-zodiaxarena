package com.l9_anagrams.dto.backoffice;

import com.l9_anagrams.enums.PackSlotType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BackofficePackSlotDto(
        @Min(1) int slotNumber,
        @NotNull PackSlotType slotType) {
}
