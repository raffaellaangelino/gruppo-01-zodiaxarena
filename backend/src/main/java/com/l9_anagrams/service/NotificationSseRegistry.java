package com.l9_anagrams.service;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Stream SSE dei giocatori (contratto §13.3): uno o più per giocatore, uno per scheda o dispositivo.
 *
 * <p>
 * Ogni stream ricorda la sessione ({@code sid} dell'access token) con cui è stato aperto, così il logout
 * chiude solo gli stream di quella sessione e non quelli degli altri dispositivi.
 */
@Service
public class NotificationSseRegistry {
	public static final String EVENT_SESSION_REVOKED = "SESSION_REVOKED";
	public static final String EVENT_READY = "READY";
	/** Motivo di {@code SESSION_REVOKED} quando la sessione è chiusa da un logout. */
	public static final String REASON_LOGOUT = "LOGOUT";

	private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();
	/** Sessione di ogni stream; assente per gli stream aperti con un token senza {@code sid}. */
	private final Map<SseEmitter, String> sessionOf = new ConcurrentHashMap<>();

	/**
	 * Apre uno stream senza timeout; restano aperti finché il client non chiude o la sessione finisce.
	 *
	 * @param sessionId {@code sid} dell'access token, {@code null} ammesso: lo stream allora non si chiude col logout
	 */
	public SseEmitter subscribe(Long playerId, String sessionId) {
		SseEmitter emitter = new SseEmitter(0L);
		register(playerId, sessionId, emitter);
		return emitter;
	}

	/** Registra lo stream e manda subito {@code READY} con {@code {}}: il client sa che lo stream è aperto. */
	void register(Long playerId, String sessionId, SseEmitter emitter) {
		emitters.computeIfAbsent(playerId, ignored -> new CopyOnWriteArrayList<>()).add(emitter);
		if (sessionId != null) {
			sessionOf.put(emitter, sessionId);
		}
		emitter.onCompletion(() -> remove(playerId, emitter));
		emitter.onTimeout(() -> remove(playerId, emitter));
		emitter.onError(ignored -> remove(playerId, emitter));
		try {
			emitter.send(SseEmitter.event().name(EVENT_READY).data(Map.of()));
		} catch (IOException | IllegalStateException exception) {
			remove(playerId, emitter);
		}
	}

	/**
	 * Manda l'evento subito a tutti gli stream del giocatore; non fa nulla se non è collegato.
	 *
	 * <p>
	 * Per gli eventi che annunciano una modifica salvata usare {@link #sendAfterCommit}: chi riceve
	 * l'evento rilegge i dati e deve trovarli già scritti.
	 */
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
	 * Manda l'evento solo dopo il commit della transazione in corso; se la transazione viene
	 * annullata non parte. Senza transazione attiva (es. nei test) parte subito.
	 */
	public void sendAfterCommit(Long playerId, String eventName, Object payload) {
		AfterCommit.run(() -> send(playerId, eventName, payload));
	}

	/**
	 * Battito ogni {@code zodiax.sse.ping-ms} (default 25 secondi).
	 *
	 * <p>
	 * È un commento {@code :ping}, che il client non vede come evento. Tiene aperte le connessioni
	 * dietro i proxy e fa scoprire gli stream chiusi.
	 */
	@Scheduled(fixedRateString = "${zodiax.sse.ping-ms:25000}", initialDelayString = "${zodiax.sse.ping-ms:25000}")
	public void ping() {
		emitters.forEach((playerId, subscribers) -> {
			for (SseEmitter emitter : subscribers) {
				try {
					emitter.send(SseEmitter.event().comment("ping"));
				} catch (IOException | IllegalStateException exception) {
					remove(playerId, emitter);
				}
			}
		});
	}

	/**
	 * Chiude tutti gli stream del giocatore (sessioni chiuse da un cambio di password o email).
	 *
	 * <p>
	 * Prima manda {@code SESSION_REVOKED}, così il client sa che non deve solo riconnettersi:
	 * se la sua sessione è ancora valida (cookie nuovi) riapre lo stream, altrimenti torna al login.
	 */
	public void closeAll(Long playerId, String reason) {
		List<SseEmitter> subscribers = emitters.remove(playerId);
		if (subscribers == null) {
			return;
		}
		for (SseEmitter emitter : subscribers) {
			sessionOf.remove(emitter);
			revoke(emitter, reason);
		}
	}

	/** Chiude solo gli stream aperti con la sessione indicata (logout); gli altri dispositivi restano collegati. */
	public void closeSession(Long playerId, String sessionId, String reason) {
		List<SseEmitter> subscribers = emitters.get(playerId);
		if (subscribers == null || sessionId == null) {
			return;
		}
		for (SseEmitter emitter : subscribers) {
			if (Objects.equals(sessionOf.get(emitter), sessionId)) {
				remove(playerId, emitter);
				revoke(emitter, reason);
			}
		}
	}

	private static void revoke(SseEmitter emitter, String reason) {
		try {
			emitter.send(SseEmitter.event().name(EVENT_SESSION_REVOKED).data(Map.of("reason", reason)));
			emitter.complete();
		} catch (IOException | IllegalStateException exception) {
			// stream già chiuso dal client
		}
	}

	private void remove(Long playerId, SseEmitter emitter) {
		sessionOf.remove(emitter);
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
