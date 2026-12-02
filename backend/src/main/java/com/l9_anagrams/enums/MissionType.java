package com.l9_anagrams.enums;

/**
 * Il controllo di una missione, scritto nel codice (MissionRules).
 * Le missioni sulle partite contano solo le sfide premiate per quel giocatore.
 */
public enum MissionType {
	/** +1 per ogni sfida giocata. */
	PLAY_CHALLENGES,
	/** +1 per ogni vittoria. */
	WIN_CHALLENGES,
	/** +1 per ogni vittoria in una sfida ricevuta (il giocatore è lo sfidato). */
	WIN_AS_CHALLENGED,
	/** +1 per ogni avversario non ancora affrontato nel periodo. */
	DISTINCT_OPPONENTS,
	/** +1 per ogni vittoria per KO. */
	WIN_BY_KO,
	/** +1 per ogni vittoria in al massimo maxRounds round. */
	WIN_WITHIN_ROUNDS,
	/** +1 per ogni vittoria con almeno minPv PV rimasti. */
	WIN_WITH_MARGIN,
	/** + creature avversarie sconfitte (anche se perdi). */
	DEFEAT_CREATURES,
	/** + danni inflitti ai PV avversari (anche se perdi). */
	DEAL_PV_DAMAGE,
	/** +1 per ogni vittoria con almeno una carta di element nel mazzo (Ascendente compreso). */
	WIN_WITH_ELEMENT,
	/** Come WIN_WITH_ELEMENT, con l'elemento del segno della stagione. */
	WIN_WITH_SEASON_ELEMENT,
	/** +1 per ogni Rotolo (replay) segnato come visto. */
	WATCH_REPLAYS;

	/** true se avanza a fine sfida; false per WATCH_REPLAYS, che avanza in POST /api/matches/{id}/seen. */
	public boolean isMatchBased() {
		return this != WATCH_REPLAYS;
	}
}
