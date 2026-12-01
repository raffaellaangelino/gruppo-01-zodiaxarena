package com.l9_anagrams.auth.dto;

import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.enums.God;

public record AdminUserCreatedDto(
        Long playerId,
        Long appUserId,
        String email,
        String nickName,
        PlayerResponseDto player,
        God proposedFaction) {
}
