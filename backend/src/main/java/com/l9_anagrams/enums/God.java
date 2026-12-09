package com.l9_anagrams.enums;

import com.l9_anagrams.entity.SignType;

/**
 * Dei della Fazione della fase 1 (Ade arriva con la fase 2).
 *
 * <p>
 * Ogni Dio potenzia, quando entrano in gioco, le creature del proprio elemento (regolamento §Fazione).
 * Elemento e bonus servono a descrivere le Fazioni ({@code GET /api/factions}, {@code deckImpact}): il
 * combattimento li applica nell'engine ({@code RuleAbilities}), che resta la fonte delle regole di gioco.
 */
public enum God {
	EFESTO(SignType.FIRE, 2, 0),
	POSEIDONE(SignType.WATER, 0, 3),
	DEMETRA(SignType.EARTH, 1, 1),
	ERA(SignType.AIR, 1, 1);

	private final SignType element;
	private final int atkBonus;
	private final int defBonus;

	God(SignType element, int atkBonus, int defBonus) {
		this.element = element;
		this.atkBonus = atkBonus;
		this.defBonus = defBonus;
	}

	public SignType element() {
		return element;
	}

	public int atkBonus() {
		return atkBonus;
	}

	public int defBonus() {
		return defBonus;
	}
}
