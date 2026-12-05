package com.l9_anagrams.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Primo admin creato all'avvio (zodiax.admin-bootstrap.*, variabili ADMIN_BOOTSTRAP_*).
 * Vuote = bootstrap disattivato. Non contengono mai valori nel codice: arrivano dall'ambiente.
 *
 * @param email     email dell'admin
 * @param password  password iniziale (da cambiare dopo il primo accesso)
 * @param nickname  nickname del giocatore associato
 * @param birthDate data di nascita ISO (yyyy-MM-dd): serve al segno solare del giocatore
 */
@ConfigurationProperties(prefix = "zodiax.admin-bootstrap")
public record AdminBootstrapProperties(String email, String password, String nickname, String birthDate) {

	/** Vero se tutte le variabili sono valorizzate. */
	public boolean isComplete() {
		return hasText(email) && hasText(password) && hasText(nickname) && hasText(birthDate);
	}

	/** Vero se almeno una è valorizzata (configurazione incompleta da segnalare). */
	public boolean isPartial() {
		return !isComplete() && (hasText(email) || hasText(password) || hasText(nickname) || hasText(birthDate));
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}

	@Override
	public String toString() { // i record stampano tutti i campi: mai la password nei log
		return "AdminBootstrapProperties[email=" + email + ", nickname=" + nickname + "]";
	}
}
