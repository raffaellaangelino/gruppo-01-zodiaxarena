package com.l9_anagrams.dto;

import java.time.LocalDateTime;

import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.God;

public record FriendResponseDto(
        Long playerId,
        String nickname,
        God faction,
        SignResponseDto sign,
        LocalDateTime friendsSince) {

    public static FriendResponseDto from(Player player, LocalDateTime friendsSince) {
        return new FriendResponseDto(
                player.getId(),
                player.getNickName(),
                player.getGod(),
                player.getSunSign() == null ? null : SignResponseDto.from(player.getSunSign()),
                friendsSince);
    }
}
