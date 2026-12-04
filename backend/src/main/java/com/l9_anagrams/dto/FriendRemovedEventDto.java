package com.l9_anagrams.dto;

/** Evento SSE FRIEND_REMOVED (§13.3, §19.2): playerId è il giocatore che ha tolto l'amicizia. */
public record FriendRemovedEventDto(Long playerId) {
}
