package com.l9_anagrams.enums;

/** Stato della partita di una sfida. */
public enum MatchStatus {
	PENDING,
	READY,
	/** Solo nell'evento SSE {@code MATCH_FAILED}: la transazione viene annullata e non si salva. */
	ENGINE_FAILED
}
