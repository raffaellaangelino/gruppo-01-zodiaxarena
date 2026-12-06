package com.l9_anagrams.game.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Un giocatore in partita: il Dio della sua Fazione e il mazzo.
 *
 * @param god       obbligatorio; senza Fazione {@code DeckStatsCalculator} ne mette uno qualsiasi e
 *                  salta il suo bonus
 * @param ascendant l'Ascendente del mazzo; null diventa vuoto, ma la partita lo richiede (V2)
 * @param cards     le carte di gioco nell'ordine ricevuto; la partita le mescola
 */
public record Player(God god, Optional<Ascendant> ascendant, List<Card> cards) {
	public Player {
		Objects.requireNonNull(god, "Player god is required");
		ascendant = ascendant == null ? Optional.empty() : ascendant;
		cards = List.copyOf(Objects.requireNonNull(cards, "Player cards are required"));
	}
}