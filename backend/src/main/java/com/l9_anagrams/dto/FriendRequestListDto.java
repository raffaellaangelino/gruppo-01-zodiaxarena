package com.l9_anagrams.dto;

import java.util.List;

public record FriendRequestListDto(
        List<FriendRequestItemDto> requests) {
}
