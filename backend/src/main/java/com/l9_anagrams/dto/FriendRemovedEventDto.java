package com.l9_anagrams.dto;

/**
 * Evento SSE {@code FRIEND_REMOVED} (§13.3, §19.2).
 *
 * @param playerId il giocatore che ha tolto l'amicizia
 */
public record FriendRemovedEventDto(Long playerId) {
}
