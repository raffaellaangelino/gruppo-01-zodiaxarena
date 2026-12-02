package com.l9_anagrams.service;

import java.util.EnumSet;
import java.util.Set;

import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.ChallengeDeckCardSnapshot;
import com.l9_anagrams.entity.ChallengeDeckSnapshot;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.MatchOutcome;

import tools.jackson.databind.JsonNode;

/**
 * Quello che serve alle missioni di una partita, dal punto di vista di uno dei due giocatori.
 * Si legge tutto subito (anche le relazioni LAZY del mazzo), prima di aggiornare i saldi:
 * PlayerRepo.addCredits svuota il persistence context.
 *
 * Dal GameResult dell'engine (Match.enginePayload): il lato A è lo sfidante, il lato B lo sfidato.
 * Negli eventi, "player" è il lato che subisce: in card_defeated chi perde la carta,
 * in pv_damage chi perde i PV (details.applied = PV tolti davvero).
 *
 * @param challenged      true se il giocatore è lo sfidato (sfida ricevuta)
 * @param endReason       KO, DECKS_EXHAUSTED, ROUND_LIMIT
 * @param remainingPv     PV rimasti al giocatore a fine partita
 * @param creaturesDefeated creature avversarie sconfitte dal giocatore
 * @param pvDamageDealt   danni inflitti ai PV avversari
 * @param deckElements    elementi delle carte del mazzo usato (creature e Ascendente)
 */
public record MatchFacts(
		Long matchId,
		Long playerId,
		Long opponentId,
		boolean challenged,
		boolean won,
		boolean draw,
		String endReason,
		int roundsPlayed,
		int remainingPv,
		int creaturesDefeated,
		int pvDamageDealt,
		Set<SignType> deckElements) {

	public static MatchFacts forChallenger(Match match, JsonNode result) {
		return of(match, result, true);
	}

	public static MatchFacts forChallenged(Match match, JsonNode result) {
		return of(match, result, false);
	}

	private static MatchFacts of(Match match, JsonNode result, boolean sideA) {
		String mySide = sideA ? "A" : "B";
		String opponentSide = sideA ? "B" : "A";
		MatchOutcome outcome = match.getOutcome();
		boolean won = sideA ? outcome == MatchOutcome.CHALLENGER_WIN : outcome == MatchOutcome.CHALLENGED_WIN;

		int creaturesDefeated = 0;
		int pvDamageDealt = 0;
		JsonNode log = result.path("log");
		for (int index = 0; index < log.size(); index++) {
			JsonNode event = log.get(index);
			if (!opponentSide.equals(event.path("player").asString(""))) {
				continue;
			}
			String type = event.path("type").asString("");
			if ("card_defeated".equals(type)) {
				creaturesDefeated++;
			} else if ("pv_damage".equals(type)) {
				pvDamageDealt += event.path("details").path("applied").asInt(0);
			}
		}

		return new MatchFacts(
				match.getId(),
				(sideA ? match.getChallenger() : match.getChallenged()).getId(),
				(sideA ? match.getChallenged() : match.getChallenger()).getId(),
				!sideA,
				won,
				outcome == MatchOutcome.DRAW,
				result.path("reason").asString(""),
				result.path("roundsPlayed").asInt(0),
				result.path("player" + mySide + "Pv").asInt(0),
				creaturesDefeated,
				pvDamageDealt,
				elements(sideA ? match.getChallengerDeckSnapshot() : match.getChallengedDeckSnapshot()));
	}

	private static Set<SignType> elements(ChallengeDeckSnapshot deck) {
		Set<SignType> elements = EnumSet.noneOf(SignType.class);
		if (deck == null) {
			return elements;
		}
		for (ChallengeDeckCardSnapshot card : deck.getCardSnapshots()) {
			addElement(elements, card.getCardDefinition());
		}
		addElement(elements, deck.getAscendantCardDefinition());
		return elements;
	}

	private static void addElement(Set<SignType> elements, CardDefinition card) {
		if (card != null && card.getSign() != null && card.getSign().getType() != null) {
			elements.add(card.getSign().getType());
		}
	}
}
