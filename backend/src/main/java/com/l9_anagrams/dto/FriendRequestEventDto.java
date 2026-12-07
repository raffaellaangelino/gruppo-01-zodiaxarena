package com.l9_anagrams.dto;

/**
 * Payload degli eventi SSE delle richieste d'amicizia.
 *
 * @param friendshipId per {@code DECLINED} e {@code WITHDRAWN} la riga è già cancellata
 */
public record FriendRequestEventDto(
        Long friendshipId,
        String status) {
}
