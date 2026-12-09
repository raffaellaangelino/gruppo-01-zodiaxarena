package com.l9_anagrams.enums;

/**
 * Tipi di notifica (contratto §13.1). I testi li scrive il frontend.
 *
 * <p>
 * {@code CHALLENGE_EXPIRED} va a entrambi i giocatori quando una sfida scade (B3); gli scambi scaduti
 * hanno solo l'evento SSE, il contratto non prevede una notifica.
 */
public enum NotificationType {
	CHALLENGE_RECEIVED,
	/** A entrambi i giocatori, senza esito. */
	MATCH_READY,
	CHALLENGE_DECLINED,
	CHALLENGE_EXPIRED,
	/** Lo sfidante ha ritirato la sfida. */
	CHALLENGE_CANCELLED,
	TRADE_RECEIVED,
	TRADE_ACCEPTED,
	TRADE_DECLINED,
	TRADE_WITHDRAWN,
	TRADE_INVALID,
	FRIEND_REQUEST_RECEIVED,
	FRIEND_REQUEST_ACCEPTED,
	MISSION_COMPLETED,
	/** Previsto dal contratto, non ancora inviato. */
	FACTION_WINDOW_OPEN,
	/** Previsto dal contratto, non ancora inviato. */
	SUN_GUARANTEED_NEXT
}
