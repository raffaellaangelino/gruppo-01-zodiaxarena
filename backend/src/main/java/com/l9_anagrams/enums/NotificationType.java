package com.l9_anagrams.enums;

/**
 * Tipi di notifica (contratto §13.1). I testi li scrive il frontend.
 * CHALLENGE_EXPIRED, MISSION_COMPLETED, FACTION_WINDOW_OPEN e SUN_GUARANTEED_NEXT non vengono ancora
 * creati: arriveranno con scadenze (B3), missioni (B18) e ciclo lunare (B7).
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
	FACTION_WINDOW_OPEN,
	SUN_GUARANTEED_NEXT
}
