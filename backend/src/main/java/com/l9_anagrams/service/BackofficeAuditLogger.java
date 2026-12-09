package com.l9_anagrams.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.l9_anagrams.auth.userdetails.AppUserPrincipal;

/**
 * Audit delle operazioni del backoffice che cambiano catalogo, prezzi o configurazioni.
 *
 * <p>
 * Una riga sul logger {@code AUDIT} per operazione: chi (id dell'admin), cosa, su quale entità.
 * Dentro una transazione la riga si scrive solo dopo il commit: un'operazione annullata non compare.
 */
@Component
public class BackofficeAuditLogger {
	private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");

	public enum Action {
		CREATE, UPDATE, DEACTIVATE, RESTORE, RETIRE, DELETE
	}

	public enum Entity {
		CARD, PACK, MISSION, ADMIN_USER
	}

	/**
	 * Registra un'operazione dell'admin autenticato.
	 *
	 * @param details testo libero, {@code null} ammesso; mai password o altri segreti
	 */
	public void record(Action action, Entity entity, Object entityId, String details) {
		String line = "admin=%s action=%s entity=%s id=%s details=%s"
				.formatted(currentAdminId(), action, entity, entityId, details == null ? "-" : details);
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					AUDIT.info(line);
				}
			});
		} else {
			AUDIT.info(line);
		}
	}

	/** Id dell'AppUser autenticato; {@code system} fuori da una richiesta (es. bootstrap del primo admin). */
	private static String currentAdminId() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof AppUserPrincipal principal) {
			return String.valueOf(principal.userId());
		}
		return "system";
	}
}
