package com.l9_anagrams.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import com.l9_anagrams.config.RewardsProperties;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.ChallengeDeckCardSnapshot;
import com.l9_anagrams.entity.ChallengeDeckSnapshot;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.MissionDefinition;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.Sign;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.MatchOutcome;
import com.l9_anagrams.enums.MissionPeriod;
import com.l9_anagrams.enums.MissionType;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Dati comuni ai test di crediti e missioni. */
final class RewardTestData {
	static final JsonMapper JSON = JsonMapper.builder().build();
	/** Mercoledì 2 dicembre 2026, stagione del Sagittario (dal 22 novembre). */
	static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");
	static final RewardsProperties PROPERTIES = new RewardsProperties("UTC",
			new RewardsProperties.Challenge(5, 2, 5, 1), 200);

	private RewardTestData() {
	}

	static RewardPeriods periodsAt(Instant now) {
		return periodsAt(now, "UTC");
	}

	static RewardPeriods periodsAt(Instant now, String zone) {
		return new RewardPeriods(Clock.fixed(now, ZoneId.of(zone)));
	}

	static Player player(long id) {
		Player player = new Player();
		player.setId(id);
		player.setNickName("p" + id);
		return player;
	}

	/** Partita giocata tra sfidante (lato A) e sfidato (lato B), con mazzi di un solo elemento. */
	static Match match(long id, Player challenger, Player challenged, MatchOutcome outcome) {
		return match(id, challenger, challenged, outcome, SignType.FIRE, SignType.WATER);
	}

	static Match match(long id, Player challenger, Player challenged, MatchOutcome outcome,
			SignType challengerElement, SignType challengedElement) {
		Match match = new Match();
		match.setId(id);
		match.setChallenger(challenger);
		match.setChallenged(challenged);
		match.setOutcome(outcome);
		match.setChallengerDeckSnapshot(deck(challengerElement));
		match.setChallengedDeckSnapshot(deck(challengedElement));
		return match;
	}

	static ChallengeDeckSnapshot deck(SignType element) {
		ChallengeDeckSnapshot deck = new ChallengeDeckSnapshot();
		ChallengeDeckCardSnapshot card = new ChallengeDeckCardSnapshot();
		card.setDeckSnapshot(deck);
		card.setCardDefinition(card(element));
		deck.setCardSnapshots(List.of(card));
		return deck;
	}

	static CardDefinition card(SignType element) {
		Sign sign = new Sign("Segno " + element, element, 10, 10);
		CardDefinition card = new CardDefinition();
		card.setSign(sign);
		return card;
	}

	/**
	 * GameResult dell'engine: A vince per KO in 8 round. B perde 2 creature e 7 PV (3 + 4),
	 * A perde 1 creatura e 2 PV.
	 */
	static JsonNode result() {
		return JSON.readTree("""
				{
				  "seed": 42, "outcome": "PLAYER_A_WINS", "reason": "KO",
				  "playerAPv": 8, "playerBPv": 0, "roundsPlayed": 8,
				  "playerACreaturesRemaining": 5, "playerBCreaturesRemaining": 4,
				  "log": [
				    { "type": "attack",        "round": 1, "player": "A", "card": "x", "details": { "total": 12 } },
				    { "type": "card_defeated", "round": 1, "player": "B", "card": "x", "details": { "mutualDeath": false } },
				    { "type": "pv_damage",     "round": 1, "player": "B", "card": "x", "details": { "excess": 3, "applied": 3 } },
				    { "type": "card_defeated", "round": 2, "player": "A", "card": "y", "details": { "mutualDeath": false } },
				    { "type": "pv_damage",     "round": 2, "player": "A", "card": "y", "details": { "excess": 2, "applied": 2 } },
				    { "type": "card_defeated", "round": 3, "player": "B", "card": "z", "details": { "mutualDeath": false } },
				    { "type": "pv_damage",     "round": 3, "player": "B", "card": "z", "details": { "excess": 9, "applied": 4 } }
				  ]
				}
				""");
	}

	static MissionDefinition mission(long id, MissionPeriod period, MissionType type, int target, int reward) {
		MissionDefinition mission = new MissionDefinition();
		mission.setId(id);
		mission.setCode("M" + id);
		mission.setTitle("Missione " + id);
		mission.setPeriod(period);
		mission.setType(type);
		mission.setTarget(target);
		mission.setReward(reward);
		mission.setActive(true);
		return mission;
	}
}
