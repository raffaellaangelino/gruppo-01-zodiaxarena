package com.l9_anagrams.game.domain;

/**
 * Il Dio della Fazione del giocatore. Dà il suo bonus solo alle carte del suo elemento:
 * Efesto +2 ATK, Poseidone +3 DEF, Demetra ed Era +1 ATK e +1 DEF.
 */
public enum God {
	EFESTO(Element.FUOCO),
	POSEIDONE(Element.ACQUA),
	DEMETRA(Element.TERRA),
	ERA(Element.ARIA);

	private final Element element;

	God(Element element) {
		this.element = element;
	}

	public Element element() {
		return element;
	}
}
