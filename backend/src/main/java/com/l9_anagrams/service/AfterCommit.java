package com.l9_anagrams.service;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Esegue un'azione solo se la transazione va a buon fine, per esempio una notifica SSE. */
public final class AfterCommit {
	private AfterCommit() {
	}

	/** Dopo il commit; subito se non c'è una transazione attiva (es. nei test). */
	public static void run(Runnable action) {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					action.run();
				}
			});
		} else {
			action.run();
		}
	}
}
