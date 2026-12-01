package com.l9_anagrams.dto;

import jakarta.validation.constraints.NotNull;

public record FriendRequestCreateDto(
        @NotNull Long addresseeId) {
}
