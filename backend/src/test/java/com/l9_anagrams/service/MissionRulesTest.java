package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.match;
import static com.l9_anagrams.service.RewardTestData.mission;
import static com.l9_anagrams.service.RewardTestData.player;
import static com.l9_anagrams.service.RewardTestData.result;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.MissionDefinition;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.MatchOutcome;
import com.l9_anagrams.enums.MissionPeriod;
import com.l9_anagrams.enums.MissionType;

/** Dati della partita letti dal GameResult e avanzamento per tipo di missione. */
class MissionRulesTest {

	private final Match match = match(100L, player(1L), player(2L), MatchOutcome.CHALLENGER_WIN);
	private final MatchFacts winner = MatchFacts.forChallenger(match, result());
	private final MatchFacts loser = MatchFacts.forChallenged(match, result());

	@Test
	void readsTheEngineResultFromEachSide() {
		assertEquals(1L, winner.playerId());
		assertEquals(2L, winner.opponentId());
		assertTrue(winner.won());
		assertFalse(winner.challenged());
		assertEquals("KO", winner.endReason());
		assertEquals(8, winner.roundsPlayed());
		assertEquals(8, winner.remainingPv());
		// card_defeated / pv_damage: "player" è chi perde la carta / i PV
		assertEquals(2, winner.creaturesDefeated());
		assertEquals(7, winner.pvDamageDealt());
		assertEquals(Set.of(SignType.FIRE), winner.deckElements());

		assertFalse(loser.won());
		assertTrue(loser.challenged());
		assertEquals(0, loser.remainingPv());
		assertEquals(1, loser.creaturesDefeated());
		assertEquals(2, loser.pvDamageDealt());
		assertEquals(Set.of(SignType.WATER), loser.deckElements());
	}

	@Test
	void winMissions() {
		assertEquals(1, inc(MissionType.PLAY_CHALLENGES, winner));
		assertEquals(1, inc(MissionType.PLAY_CHALLENGES, loser));
		assertEquals(1, inc(MissionType.WIN_CHALLENGES, winner));
		assertEquals(0, inc(MissionType.WIN_CHALLENGES, loser));
		assertEquals(1, inc(MissionType.WIN_BY_KO, winner));
		assertEquals(0, inc(MissionType.WIN_BY_KO, loser));
	}

	@Test
	void winAsChallengedCountsOnlyReceivedChallenges() {
		assertEquals(0, inc(MissionType.WIN_AS_CHALLENGED, winner));
		Match received = match(101L, player(1L), player(2L), MatchOutcome.CHALLENGED_WIN);
		assertEquals(1, inc(MissionType.WIN_AS_CHALLENGED, MatchFacts.forChallenged(received, result())));
	}

	@Test
	void parametrizedMissions() {
		MissionDefinition fast = mission(1L, MissionPeriod.WEEKLY, MissionType.WIN_WITHIN_ROUNDS, 2, 10);
		fast.setMaxRounds(8);
		assertEquals(1, MissionRules.increment(fast, winner, null, false));
		fast.setMaxRounds(7);
		assertEquals(0, MissionRules.increment(fast, winner, null, false));

		MissionDefinition margin = mission(2L, MissionPeriod.WEEKLY, MissionType.WIN_WITH_MARGIN, 2, 10);
		margin.setMinPv(8);
		assertEquals(1, MissionRules.increment(margin, winner, null, false));
		margin.setMinPv(9);
		assertEquals(0, MissionRules.increment(margin, winner, null, false));

		MissionDefinition fire = mission(3L, MissionPeriod.WEEKLY, MissionType.WIN_WITH_ELEMENT, 2, 10);
		fire.setElement(SignType.FIRE);
		assertEquals(1, MissionRules.increment(fire, winner, null, false));
		fire.setElement(SignType.AIR);
		assertEquals(0, MissionRules.increment(fire, winner, null, false));
	}

	@Test
	void seasonElementUsesTheSeasonSign() {
		MissionDefinition special = mission(4L, MissionPeriod.SPECIAL_WEEKLY, MissionType.WIN_WITH_SEASON_ELEMENT, 3, 30);
		assertEquals(1, MissionRules.increment(special, winner, SignType.FIRE, false));
		assertEquals(0, MissionRules.increment(special, winner, SignType.EARTH, false));
		assertEquals(0, MissionRules.increment(special, loser, SignType.WATER, false));
	}

	@Test
	void countingMissionsAdvanceEvenWhenLosing() {
		assertEquals(2, inc(MissionType.DEFEAT_CREATURES, winner));
		assertEquals(1, inc(MissionType.DEFEAT_CREATURES, loser));
		assertEquals(7, inc(MissionType.DEAL_PV_DAMAGE, winner));
		assertEquals(2, inc(MissionType.DEAL_PV_DAMAGE, loser));
	}

	@Test
	void distinctOpponentsAndReplays() {
		MissionDefinition opponents = mission(5L, MissionPeriod.WEEKLY, MissionType.DISTINCT_OPPONENTS, 5, 15);
		assertEquals(1, MissionRules.increment(opponents, loser, null, true));
		assertEquals(0, MissionRules.increment(opponents, loser, null, false));
		assertEquals(0, inc(MissionType.WATCH_REPLAYS, winner));
	}

	private static int inc(MissionType type, MatchFacts facts) {
		return MissionRules.increment(mission(9L, MissionPeriod.DAILY, type, 10, 1), facts, null, false);
	}
}
