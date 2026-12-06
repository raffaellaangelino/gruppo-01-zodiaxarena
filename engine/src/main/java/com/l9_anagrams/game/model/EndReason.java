package com.l9_anagrams.game.model;

/** Perché è finita la partita. */
public enum EndReason {
	/** Almeno un giocatore è arrivato a 0 PV. */
	KO,
	/** Un giocatore non ha più carte da mettere in gioco: decidono gli spareggi. */
	DECKS_EXHAUSTED,
	/** Si è arrivati al limite di 30 round: decidono gli spareggi. */
	ROUND_LIMIT
}