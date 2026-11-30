package com.l9_anagrams.game.validation;

import com.l9_anagrams.game.domain.Ascendant;
import com.l9_anagrams.game.domain.Card;
import java.util.List;
import java.util.Optional;

/**
 * Un mazzo da validare: l'Ascendente e le carte di gioco, senza il Dio (non fa parte del mazzo).
 * Può essere una bozza: Ascendente assente e meno di 7 carte sono ammessi e diventano problemi.
 */
public record DeckInput(Optional<Ascendant> ascendant, List<Card> cards) {
	public DeckInput {
		ascendant = ascendant == null ? Optional.empty() : ascendant;
		cards = cards == null ? List.of() : List.copyOf(cards);
	}
}
