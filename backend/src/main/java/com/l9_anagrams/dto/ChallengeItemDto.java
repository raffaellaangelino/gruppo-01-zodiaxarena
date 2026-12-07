package com.l9_anagrams.dto;

import java.time.LocalDateTime;

import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.ChallengeCancelReason;
import com.l9_anagrams.enums.ChallengeStatus;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Una sfida nelle liste {@code TO_PLAY} e {@code SENT}.
 *
 * @param direction    {@code RECEIVED} o {@code SENT}, dal punto di vista di chi guarda
 * @param opponent     l'altro giocatore della sfida
 * @param matchId      {@code null} finché la sfida non è stata giocata
 * @param cancelReason valorizzato solo per le sfide rifiutate, ritirate o scadute
 */
public record ChallengeItemDto(
		Long id,
		ChallengeStatus status,
		String direction,
		PlayerReferenceDto opponent,
		LocalDateTime createdAt,
		LocalDateTime expiresAt,
		@Schema(description = "The challenge was rewarded for the viewer: they received end-of-challenge credits "
				+ "(within the daily limit and the one-per-opponent limit). Always false before the match is played")
		boolean rewarded,
		Long matchId,
		ChallengeCancelReason cancelReason) {
	/** @param rewarded la sfida è stata premiata per chi guarda (crediti di fine sfida ricevuti) */
	public static ChallengeItemDto from(Challenge challenge, Player opponent, String direction, boolean rewarded) {
		Long matchId = challenge.getMatch() == null ? null : challenge.getMatch().getId();
		return new ChallengeItemDto(
				challenge.getId(),
				challenge.getStatus(),
				direction,
				PlayerReferenceDto.from(opponent),
				challenge.getCreatedAt(),
				challenge.getExpiresAt(),
				rewarded,
				matchId,
				challenge.getCancelReason());
	}
}
