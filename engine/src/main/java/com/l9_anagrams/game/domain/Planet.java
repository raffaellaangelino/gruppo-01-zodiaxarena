package com.l9_anagrams.game.domain;

/**
 * Il pianeta di una carta, con i bonus che aggiunge quando la carta entra in gioco.
 *
 * @param name         il nome del catalogo (es. "Sole"); la validazione lo confronta in maiuscolo
 * @param attackBonus  bonus ATK, mai negativo
 * @param defenseBonus bonus DEF, mai negativo
 */
public record Planet(String name, int attackBonus, int defenseBonus) {
	public Planet {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("Planet name is required");
		}
		if (attackBonus < 0 || defenseBonus < 0) {
			throw new IllegalArgumentException("Planet bonuses cannot be negative");
		}
	}
}