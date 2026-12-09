package com.l9_anagrams.dto;

/**
 * Payload degli eventi SSE delle sfide ({@code CHALLENGE_RECEIVED}, {@code CHALLENGE_STATUS_CHANGED},
 * {@code MATCH_READY}, {@code MATCH_FAILED}).
 *
 * @param matchId {@code null} finché la sfida non è stata accettata
 * @param status  stato della sfida o, per gli eventi della partita, della partita
 */
public record ChallengeEventDto(
		Long challengeId,
		Long matchId,
		String status) {
}
