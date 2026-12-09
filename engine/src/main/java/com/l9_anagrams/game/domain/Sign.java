package com.l9_anagrams.game.domain;

import java.util.Objects;

/**
 * Il segno zodiacale di una carta.
 *
 * @param name    il nome del catalogo; l'Ascendente si confronta su questo
 * @param element l'elemento, da cui dipendono abilità e vantaggi
 * @param attack  ATK base, ignorato per i segni d'Aria (si tira in partita)
 * @param defense DEF base, ignorata per i segni d'Aria (si tira in partita)
 */
public record Sign(String name, Element element, int attack, int defense) {
	public Sign {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("Sign name is required");
		}
		Objects.requireNonNull(element, "Sign element is required");
		if (attack < 0 || defense < 0) {
			throw new IllegalArgumentException("Sign stats cannot be negative");
		}
	}
}