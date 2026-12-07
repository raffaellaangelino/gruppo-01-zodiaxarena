package com.l9_anagrams.enums;

/**
 * Cosa esce in uno slot del pacchetto: una rarità fissa oppure la Stella.
 *
 * <p>
 * La rarità della Stella si tira con le probabilità del pacchetto ({@code PackStarOdds}).
 */
public enum PackSlotType {
	COMMON(CardRarity.COMMON),
	RARE(CardRarity.RARE),
	EPIC(CardRarity.EPIC),
	LEGENDARY(CardRarity.LEGENDARY),
	ASCENDANT(CardRarity.ASCENDANT),
	STAR(null);

	private final CardRarity fixedRarity;

	PackSlotType(CardRarity fixedRarity) {
		this.fixedRarity = fixedRarity;
	}

	/** Rarità garantita dallo slot; {@code null} per la Stella. */
	public CardRarity fixedRarity() {
		return fixedRarity;
	}

	public boolean isStar() {
		return this == STAR;
	}
}
