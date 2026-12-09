package com.l9_anagrams.dto.home;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.l9_anagrams.dto.PlayerReferenceDto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Una voce di "Ti aspettano".
 *
 * <p>
 * I campi presenti dipendono da {@code kind}: {@code CHALLENGE_RECEIVED} (id sfida, from, receivedAt),
 * {@code REPLAY_UNSEEN} (id partita, opponent), {@code TRADE_RECEIVED} (id scambio, from, cardsOffered,
 * cardsRequested, expiresAt).
 */
@Schema(description = "Something waiting for the player; fields depend on kind")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WaitingItemDto(
		@Schema(example = "CHALLENGE_RECEIVED", allowableValues = { "CHALLENGE_RECEIVED", "REPLAY_UNSEEN", "TRADE_RECEIVED" })
		String kind,
		@Schema(description = "Challenge id, match id or trade id, depending on kind", example = "31") Long id,
		PlayerReferenceDto from,
		PlayerReferenceDto opponent,
		LocalDateTime receivedAt,
		@Schema(description = "Cards the player would receive") Integer cardsOffered,
		@Schema(description = "Cards the player would give") Integer cardsRequested,
		@Schema(description = "Expiry: createdAt + 7 days") LocalDateTime expiresAt) {

	public static final String CHALLENGE_RECEIVED = "CHALLENGE_RECEIVED";
	public static final String REPLAY_UNSEEN = "REPLAY_UNSEEN";
	public static final String TRADE_RECEIVED = "TRADE_RECEIVED";

	public static WaitingItemDto challengeReceived(Long challengeId, PlayerReferenceDto from, LocalDateTime receivedAt) {
		return new WaitingItemDto(CHALLENGE_RECEIVED, challengeId, from, null, receivedAt, null, null, null);
	}

	public static WaitingItemDto replayUnseen(Long matchId, PlayerReferenceDto opponent) {
		return new WaitingItemDto(REPLAY_UNSEEN, matchId, null, opponent, null, null, null, null);
	}

	public static WaitingItemDto tradeReceived(Long tradeId, PlayerReferenceDto from, int cardsOffered,
			int cardsRequested, LocalDateTime expiresAt) {
		return new WaitingItemDto(TRADE_RECEIVED, tradeId, from, null, null, cardsOffered, cardsRequested, expiresAt);
	}
}
