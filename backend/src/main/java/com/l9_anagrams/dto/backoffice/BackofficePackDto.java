package com.l9_anagrams.dto.backoffice;

import java.time.Instant;
import java.util.List;

import com.l9_anagrams.entity.PackDefinition;
import com.l9_anagrams.enums.PackPurchaseLimit;

public record BackofficePackDto(
        Long id,
        String code,
        String name,
        String role,
        int price,
        PackPurchaseLimit purchaseLimit,
        Instant releasedAt,
        boolean active,
        int sortOrder,
        List<BackofficePackSlotDto> slots,
        List<BackofficePackStarOddsDto> starOdds) {

    public static BackofficePackDto from(PackDefinition pack) {
        return new BackofficePackDto(
                pack.getId(),
                pack.getCode(),
                pack.getName(),
                pack.getRole(),
                pack.getPrice(),
                pack.getPurchaseLimit(),
                pack.getReleasedAt(),
                pack.isActive(),
                pack.getSortOrder(),
                pack.getSlots().stream()
                        .map(slot -> new BackofficePackSlotDto(slot.getSlotNumber(), slot.getSlotType()))
                        .toList(),
                pack.getStarOdds().stream()
                        .map(odds -> new BackofficePackStarOddsDto(odds.getRarity(), odds.getProbability()))
                        .toList());
    }
}
