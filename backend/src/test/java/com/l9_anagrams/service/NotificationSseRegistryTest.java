package com.l9_anagrams.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Stream SSE (B6/B20): READY all'apertura, eventi dopo il commit, :ping, logout di una sola sessione. */
class NotificationSseRegistryTest {

	private final NotificationSseRegistry registry = new NotificationSseRegistry();

	@AfterEach
	void clearTransaction() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	void subscribingSendsReadyWithAnEmptyObject() {
		RecordingEmitter emitter = new RecordingEmitter();

		registry.register(7L, "s1", emitter);

		assertEquals(List.of("event:READY\ndata:{}\n\n"), emitter.sent);
	}

	@Test
	void eventIsSentOnlyAfterCommit() {
		RecordingEmitter emitter = subscribed(7L, "s1");
		TransactionSynchronizationManager.initSynchronization();

		registry.sendAfterCommit(7L, "TRADE_STATUS_CHANGED", "x");
		assertTrue(emitter.sent.isEmpty(), "nessun evento prima del commit");

		List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
		TransactionSynchronizationUtils.invokeAfterCommit(synchronizations);

		assertEquals(1, emitter.sent.size());
		assertTrue(emitter.sent.get(0).startsWith("event:TRADE_STATUS_CHANGED\n"));
	}

	@Test
	void eventIsNeverSentWhenTheTransactionRollsBack() {
		RecordingEmitter emitter = subscribed(7L, "s1");
		TransactionSynchronizationManager.initSynchronization();

		registry.sendAfterCommit(7L, "TRADE_STATUS_CHANGED", "x");
		List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
		TransactionSynchronizationUtils.invokeAfterCompletion(synchronizations,
				TransactionSynchronization.STATUS_ROLLED_BACK);

		assertTrue(emitter.sent.isEmpty());
	}

	@Test
	void pingIsACommentAndNotAnEvent() {
		RecordingEmitter first = subscribed(7L, "s1");
		RecordingEmitter second = subscribed(8L, null);

		registry.ping();

		assertEquals(List.of(":ping\n\n"), first.sent);
		assertEquals(List.of(":ping\n\n"), second.sent);
	}

	@Test
	void logoutClosesOnlyTheStreamsOfThatSession() {
		RecordingEmitter loggedOut = subscribed(7L, "s1");
		RecordingEmitter otherDevice = subscribed(7L, "s2");

		registry.closeSession(7L, "s1", NotificationSseRegistry.REASON_LOGOUT);

		assertEquals(List.of("event:SESSION_REVOKED\ndata:{reason=LOGOUT}\n\n"), loggedOut.sent);
		assertTrue(loggedOut.completed);
		assertTrue(otherDevice.sent.isEmpty());
		assertFalse(otherDevice.completed);

		// lo stream chiuso non riceve più nulla, l'altro sì
		registry.send(7L, "CHALLENGE_RECEIVED", "x");
		assertEquals(1, loggedOut.sent.size());
		assertEquals(1, otherDevice.sent.size());
	}

	@Test
	void logoutWithoutSessionClosesNothing() {
		RecordingEmitter stream = subscribed(7L, null);

		registry.closeSession(7L, null, NotificationSseRegistry.REASON_LOGOUT);

		assertFalse(stream.completed);
	}

	@Test
	void credentialChangeStillClosesEverySession() {
		RecordingEmitter first = subscribed(7L, "s1");
		RecordingEmitter second = subscribed(7L, "s2");

		registry.closeAll(7L, "PASSWORD_CHANGED");

		assertTrue(first.completed && second.completed);
	}

	/** Stream aperto, con il READY iniziale già tolto dall'elenco. */
	private RecordingEmitter subscribed(Long playerId, String sessionId) {
		RecordingEmitter emitter = new RecordingEmitter();
		registry.register(playerId, sessionId, emitter);
		emitter.sent.clear();
		return emitter;
	}

	/** SseEmitter che registra gli eventi mandati invece di scriverli su una risposta HTTP. */
	private static final class RecordingEmitter extends SseEmitter {
		private final List<String> sent = new CopyOnWriteArrayList<>();
		private boolean completed;

		@Override
		public void send(SseEventBuilder builder) throws IOException {
			StringBuilder text = new StringBuilder();
			builder.build().forEach(part -> text.append(part.getData()));
			sent.add(text.toString());
		}

		@Override
		public void complete() {
			completed = true;
		}
	}
}
