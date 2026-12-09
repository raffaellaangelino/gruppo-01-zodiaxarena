package com.l9_anagrams.dto;

import java.time.LocalDateTime;

import com.l9_anagrams.entity.Friendship;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.FriendshipStatus;

/** @param direction {@code SENT} o {@code RECEIVED}, dal punto di vista di chi guarda */
public record FriendRequestItemDto(
        Long id,
        FriendshipStatus status,
        String direction,
        PlayerReferenceDto requester,
        PlayerReferenceDto addressee,
        LocalDateTime createdAt,
        LocalDateTime acceptedAt) {

    public static FriendRequestItemDto from(Friendship friendship, String direction) {
        Player requester = friendship.getRequester();
        Player addressee = requester.getId().equals(friendship.getPlayerLow().getId())
                ? friendship.getPlayerHigh()
                : friendship.getPlayerLow();

        return new FriendRequestItemDto(
                friendship.getId(),
                friendship.getStatus(),
                direction,
                PlayerReferenceDto.from(requester),
                PlayerReferenceDto.from(addressee),
                friendship.getCreatedAt(),
                friendship.getAcceptedAt());
    }
}
