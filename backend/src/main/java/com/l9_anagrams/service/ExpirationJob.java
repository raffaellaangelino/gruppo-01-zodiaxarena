package com.l9_anagrams.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scadenza anche senza richieste (B3).
 *
 * <p>
 * Ogni {@code zodiax.expiration.check-ms} (default 60 secondi) porta a EXPIRED le sfide e gli scambi
 * PENDING oltre la scadenza. Ogni riga ha la sua transazione: un errore su una non ferma le altre,
 * e la prossima esecuzione ci riprova.
 */
@Component
public class ExpirationJob {
	private static final Logger log = LoggerFactory.getLogger(ExpirationJob.class);

	private final ExpirationService expirationService;
	private volatile boolean backfilled;

	public ExpirationJob(ExpirationService expirationService) {
		this.expirationService = expirationService;
	}

	/** Alla prima esecuzione completa anche le scadenze mancanti delle righe create prima di B3. */
	@Scheduled(initialDelayString = "${zodiax.expiration.initial-delay-ms:30000}",
			fixedDelayString = "${zodiax.expiration.check-ms:60000}")
	public void expireDue() {
		if (!backfilled) {
			int completed = expirationService.backfillMissingExpiry();
			backfilled = true;
			if (completed > 0) {
				log.info("Set expiresAt on {} pending challenges and trades created before expirations", completed);
			}
		}
		for (Long id : expirationService.dueChallengeIds()) {
			try {
				expirationService.expireChallenge(id);
			} catch (RuntimeException exception) {
				log.warn("Could not expire challenge {}: {}", id, exception.getMessage());
			}
		}
		for (Long id : expirationService.dueTradeIds()) {
			try {
				expirationService.expireTrade(id);
			} catch (RuntimeException exception) {
				log.warn("Could not expire trade {}: {}", id, exception.getMessage());
			}
		}
	}
}
