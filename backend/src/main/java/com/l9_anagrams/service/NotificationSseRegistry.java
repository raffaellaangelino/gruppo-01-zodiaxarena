package com.l9_anagrams.service;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class NotificationSseRegistry {
	public static final String EVENT_SESSION_REVOKED = "SESSION_REVOKED";

	private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

	public SseEmitter subscribe(Long playerId) {
		SseEmitter emitter = new SseEmitter(0L);
		emitters.computeIfAbsent(playerId, ignored -> new CopyOnWriteArrayList<>()).add(emitter);
		emitter.onCompletion(() -> remove(playerId, emitter));
		emitter.onTimeout(() -> remove(playerId, emitter));
		emitter.onError(ignored -> remove(playerId, emitter));
		return emitter;
	}

	public void send(Long playerId, String eventName, Object payload) {
		List<SseEmitter> subscribers = emitters.get(playerId);
		if (subscribers == null) {
			return;
		}
		for (SseEmitter emitter : subscribers) {
			try {
				emitter.send(SseEmitter.event().name(eventName).data(payload));
			} catch (IOException | IllegalStateException exception) {
				remove(playerId, emitter);
			}
		}
	}

	/**
	 * Chiude tutti gli stream del giocatore (sessioni chiuse da un cambio di password o email).
	 * Prima manda SESSION_REVOKED, così il client sa che non deve solo riconnettersi:
	 * se la sua sessione è ancora valida (cookie nuovi) riapre lo stream, altrimenti torna al login.
	 */
	public void closeAll(Long playerId, String reason) {
		List<SseEmitter> subscribers = emitters.remove(playerId);
		if (subscribers == null) {
			return;
		}
		for (SseEmitter emitter : subscribers) {
			try {
				emitter.send(SseEmitter.event().name(EVENT_SESSION_REVOKED).data(Map.of("reason", reason)));
				emitter.complete();
			} catch (IOException | IllegalStateException exception) {
				// stream già chiuso dal client
			}
		}
	}

	private void remove(Long playerId, SseEmitter emitter) {
		List<SseEmitter> subscribers = emitters.get(playerId);
		if (subscribers == null) {
			return;
		}
		subscribers.remove(emitter);
		if (subscribers.isEmpty()) {
			emitters.remove(playerId, subscribers);
		}
	}
}
