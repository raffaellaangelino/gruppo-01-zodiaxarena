package com.l9_anagrams.service;

import java.util.Locale;
import java.util.Set;

/**
 * Nickname che coincidono con un percorso fisso sotto {@code /api/players} ({@code search}, {@code me}).
 *
 * <p>
 * Il profilo pubblico {@code GET /api/players/{nickname}} non sarebbe raggiungibile, quindi non si possono
 * registrare né scegliere (NICKNAME_TAKEN). Il confronto ignora le maiuscole, come l'unicità dei nickname.
 */
public final class ReservedNicknames {
	private static final Set<String> RESERVED = Set.of("search", "me");

	private ReservedNicknames() {
	}

	public static boolean isReserved(String nickname) {
		return nickname != null && RESERVED.contains(nickname.trim().toLowerCase(Locale.ROOT));
	}
}
