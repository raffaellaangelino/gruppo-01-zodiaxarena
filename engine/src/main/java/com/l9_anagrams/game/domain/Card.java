package com.l9_anagrams.game.domain;

import java.util.Objects;

/** Una carta di gioco: segno, pianeta e Casa, tutti obbligatori. */
public record Card(Sign sign, Planet planet, House house) {
	public Card {
		Objects.requireNonNull(sign, "Card sign is required");
		Objects.requireNonNull(planet, "Card planet is required");
		Objects.requireNonNull(house, "Card house is required");
	}

	/** Nome della carta nel log della partita, ad esempio "Ariete / Sole / Casa I". */
	public String label() {
		return sign.name() + " / " + planet.name() + " / Casa " + house;
	}
}
