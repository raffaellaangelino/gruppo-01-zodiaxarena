package com.l9_anagrams.service;

import com.l9_anagrams.entity.MissionDefinition;
import com.l9_anagrams.entity.SignType;

/** Di quanto avanza una missione per una sfida premiata. */
final class MissionRules {
	private MissionRules() {
	}

	/**
	 * Avanzamento di una missione per una sfida premiata; {@code WATCH_REPLAYS} avanza solo col Rotolo.
	 *
	 * @param seasonElement elemento del segno della stagione ({@code WIN_WITH_SEASON_ELEMENT}); {@code null} ammesso
	 * @param newOpponent   {@code true} se l'avversario non è ancora stato affrontato nel periodo
	 *                      ({@code DISTINCT_OPPONENTS})
	 * @return 0 se la partita non conta per la missione
	 */
	static int increment(MissionDefinition mission, MatchFacts facts, SignType seasonElement, boolean newOpponent) {
		boolean won = facts.won();
		return switch (mission.getType()) {
			case PLAY_CHALLENGES -> 1;
			case WIN_CHALLENGES -> won ? 1 : 0;
			case WIN_AS_CHALLENGED -> won && facts.challenged() ? 1 : 0;
			case DISTINCT_OPPONENTS -> newOpponent ? 1 : 0;
			case WIN_BY_KO -> won && "KO".equals(facts.endReason()) ? 1 : 0;
			case WIN_WITHIN_ROUNDS -> won && mission.getMaxRounds() != null
					&& facts.roundsPlayed() <= mission.getMaxRounds() ? 1 : 0;
			case WIN_WITH_MARGIN -> won && mission.getMinPv() != null
					&& facts.remainingPv() >= mission.getMinPv() ? 1 : 0;
			case DEFEAT_CREATURES -> facts.creaturesDefeated();
			case DEAL_PV_DAMAGE -> facts.pvDamageDealt();
			case WIN_WITH_ELEMENT -> won && facts.deckElements().contains(mission.getElement()) ? 1 : 0;
			case WIN_WITH_SEASON_ELEMENT -> won && seasonElement != null
					&& facts.deckElements().contains(seasonElement) ? 1 : 0;
			case WATCH_REPLAYS -> 0;
		};
	}
}
