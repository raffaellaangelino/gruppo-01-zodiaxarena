package com.l9_anagrams.enums;

/**
 * Il controllo di una missione, scritto nel codice ({@code MissionRules}).
 *
 * <p>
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
	/** +1 per ogni vittoria in al massimo {@code maxRounds} round. */
	WIN_WITHIN_ROUNDS,
	/** +1 per ogni vittoria con almeno {@code minPv} PV rimasti. */
	WIN_WITH_MARGIN,
	/** + creature avversarie sconfitte (anche se perdi). */
	DEFEAT_CREATURES,
	/** + danni inflitti ai PV avversari (anche se perdi). */
	DEAL_PV_DAMAGE,
	/** +1 per ogni vittoria con almeno una carta di {@code element} nel mazzo (Ascendente compreso). */
	WIN_WITH_ELEMENT,
	/** Come {@link #WIN_WITH_ELEMENT}, con l'elemento del segno della stagione. */
	WIN_WITH_SEASON_ELEMENT,
	/** +1 per ogni Rotolo (replay) segnato come visto. */
	WATCH_REPLAYS;

	/** {@code false} solo per {@link #WATCH_REPLAYS}, che avanza quando si apre il Rotolo e non a fine sfida. */
	public boolean isMatchBased() {
		return this != WATCH_REPLAYS;
	}
}
