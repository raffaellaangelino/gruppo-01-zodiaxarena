package com.l9_anagrams.game.domain;

/** Elemento di un segno. Ogni elemento batte quello successivo: Acqua, Fuoco, Terra, Aria, Acqua. */
public enum Element {
	ACQUA,
	FUOCO,
	TERRA,
	ARIA;

	/** Vero se questo elemento ha il vantaggio (+1 ATK) attaccando {@code other}. Mai su sé stesso. */
	public boolean beats(Element other) {
		return switch (this) {
			case ACQUA -> other == FUOCO;
			case FUOCO -> other == TERRA;
			case TERRA -> other == ARIA;
			case ARIA -> other == ACQUA;
		};
	}
}
