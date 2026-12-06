package com.l9_anagrams.game.model;

import com.l9_anagrams.game.domain.Player;
import java.util.Objects;
import java.util.Optional;

/**
 * Richiesta di partita.
 *
 * @param player1 il giocatore sul lato A
 * @param player2 il giocatore sul lato B
 * @param seed    il seed del mescolamento e dei tiri d'Aria; se manca se ne genera uno casuale.
 *                Con lo stesso seed e gli stessi mazzi la partita è identica
 */
public record GameInput(Player player1, Player player2, Optional<Long> seed) {
	public GameInput {
		Objects.requireNonNull(player1, "Player A is required");
		Objects.requireNonNull(player2, "Player B is required");
		seed = seed == null ? Optional.empty() : seed;
	}
}
