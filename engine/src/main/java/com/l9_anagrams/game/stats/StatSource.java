package com.l9_anagrams.game.stats;

/**
 * Origine di un contributo ad ATK o DEF, con i nomi del contratto API (§4.3, §5.1).
 * Qui ci sono solo i bonus fissi di una carta nel mazzo: il vantaggio di elemento dipende
 * dall'avversario e non compare.
 */
public enum StatSource {
	/** Valore base del segno. */
	SIGN_BASE,
	/** Segni d'Aria: il valore base si tira (2d4 × 2) quando la carta entra in gioco. */
	AIR_ROLL,
	/** Bonus del pianeta. */
	PLANET,
	/** Abilità dell'elemento (Fuoco +1 ATK, Acqua +1 DEF). */
	ELEMENT,
	/** Bonus del Dio della Fazione sulle carte del suo elemento. */
	GOD,
	/** +1 ATK alle carte dello stesso segno dell'Ascendente. */
	ASCENDANT,
	/** Abilità della Casa I (+2 DEF). */
	HOUSE_I
}
