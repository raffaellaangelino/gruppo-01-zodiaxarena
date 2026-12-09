package com.l9_anagrams.enums;

/** Perché il giocatore ha ricevuto crediti (registro CreditTransaction). */
public enum CreditReason {
	/** Fine sfida: vittoria o sfida giocata (sconfitta/pareggio). */
	CHALLENGE,
	/** Missione completata. */
	MISSION,
	/** Mazzo natale completato (una sola volta per giocatore). */
	NATAL_DECK
}
