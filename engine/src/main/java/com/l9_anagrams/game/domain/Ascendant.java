package com.l9_anagrams.game.domain;

import java.util.Objects;

/**
 * L'Ascendente del mazzo: dà +1 ATK alle carte dello stesso segno. Le carte si confrontano per
 * nome del segno, senza distinguere maiuscole e minuscole.
 */
public record Ascendant(Sign sign) {
	public Ascendant {
		Objects.requireNonNull(sign, "Ascendant sign is required");
	}
}
