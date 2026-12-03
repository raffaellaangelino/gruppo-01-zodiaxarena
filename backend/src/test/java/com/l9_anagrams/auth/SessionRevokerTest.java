package com.l9_anagrams.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.service.NotificationSseRegistry;

class SessionRevokerTest {

	private final RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);

	@Test
	void revokeAllMarksTheChangeTruncatedToSecondsDeletesRefreshTokensAndClosesStreams() {
		NotificationSseRegistry registry = mock(NotificationSseRegistry.class);
		SessionRevoker revoker = new SessionRevoker(refreshTokenService, registry,
				Clock.fixed(Instant.parse("2026-12-02T10:00:05.700Z"), ZoneOffset.UTC));
		AppUser user = new AppUser();
		user.setId(7L);

		revoker.revokeAll(user, "PASSWORD_CHANGED");

		assertEquals(Instant.parse("2026-12-02T10:00:05Z"), user.getCredentialsChangedAt());
		verify(refreshTokenService).revokeAllSessions(7L);
		// senza transazione attiva AfterCommit esegue subito
		verify(registry).closeAll(7L, "PASSWORD_CHANGED");
	}

	@Test
	void closeAllSendsSessionRevokedAndCompletesEveryStreamOfThePlayer() {
		NotificationSseRegistry registry = new NotificationSseRegistry();
		List<String> sent = new CopyOnWriteArrayList<>();
		RecordingEmitter first = new RecordingEmitter(sent);
		RecordingEmitter second = new RecordingEmitter(sent);
		registerEmitter(registry, 7L, first);
		registerEmitter(registry, 7L, second);

		registry.closeAll(7L, "EMAIL_CHANGED");

		assertEquals(2, sent.size());
		assertTrue(sent.stream().allMatch(s -> s.contains("SESSION_REVOKED") && s.contains("EMAIL_CHANGED")));
		assertTrue(first.completed && second.completed);
		// rimossi dal registro: un nuovo evento non arriva più
		sent.clear();
		registry.send(7L, "TEST", "x");
		assertTrue(sent.isEmpty());
	}

	/** Mette l'emitter nella mappa interna del registro, come farebbe subscribe(). */
	@SuppressWarnings("unchecked")
	private static void registerEmitter(NotificationSseRegistry registry, Long playerId, SseEmitter emitter) {
		try {
			var field = NotificationSseRegistry.class.getDeclaredField("emitters");
			field.setAccessible(true);
			var map = (java.util.Map<Long, List<SseEmitter>>) field.get(registry);
			map.computeIfAbsent(playerId, ignored -> new CopyOnWriteArrayList<>()).add(emitter);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** SseEmitter che registra gli eventi mandati invece di scriverli su una risposta HTTP. */
	private static final class RecordingEmitter extends SseEmitter {
		private final List<String> sent;
		private boolean completed;

		RecordingEmitter(List<String> sent) {
			this.sent = sent;
		}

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
