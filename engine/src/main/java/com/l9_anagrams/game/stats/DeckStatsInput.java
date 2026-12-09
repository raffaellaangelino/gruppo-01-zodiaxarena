package com.l9_anagrams.game.stats;

import java.util.List;
import java.util.Optional;

import com.l9_anagrams.game.domain.Ascendant;
import com.l9_anagrams.game.domain.Card;
import com.l9_anagrams.game.domain.God;

/**
 * Carte di cui calcolare le statistiche effettive, con il Dio e l'Ascendente del giocatore.
 *
 * <p>
 * Le carte non devono formare un mazzo valido: il backend può mandare anche le carte candidate
 * per uno slot. Il Dio è facoltativo (giocatore senza Fazione): senza Dio non c'è il suo bonus.
 * </p>
 *
 * @param god       il Dio della Fazione, oppure null
 * @param ascendant l'Ascendente del mazzo, se c'è
 * @param cards     le carte, nell'ordine in cui il backend vuole le risposte
 */
public record DeckStatsInput(God god, Optional<Ascendant> ascendant, List<Card> cards) {
	public DeckStatsInput {
		ascendant = ascendant == null ? Optional.empty() : ascendant;
		cards = cards == null ? List.of() : List.copyOf(cards);
	}
}
