package com.l9_anagrams.enums;

/** Perché una sfida si è chiusa senza partita. */
public enum ChallengeCancelReason {
	DECLINED,
	WITHDRAWN,
	/** Previsto dal contratto, non ancora usato. */
	DECK_CHANGED,
	EXPIRED,
	/** Previsto dal contratto, non ancora usato. */
	CANCELLED
}
