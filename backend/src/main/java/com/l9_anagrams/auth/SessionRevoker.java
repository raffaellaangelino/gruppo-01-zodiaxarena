package com.l9_anagrams.auth;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.service.AfterCommit;
import com.l9_anagrams.service.NotificationSseRegistry;

/**
 * Chiude tutte le sessioni di un utente dopo un cambio delle credenziali.
 *
 * <ul>
 * <li>access token: {@code credentialsChangedAt} fa rifiutare quelli emessi prima ({@code JwtAuthFilter});</li>
 * <li>refresh token: cancellati;</li>
 * <li>stream SSE: chiusi dopo il commit, con l'evento {@code SESSION_REVOKED}.</li>
 * </ul>
 *
 * <p>
 * Chi ha fatto il cambio riceve subito una sessione nuova ({@link AuthSessionService#start}).
 */
@Component
public class SessionRevoker {
	private final RefreshTokenService refreshTokenService;
	private final NotificationSseRegistry sseRegistry;
	private final Clock clock;

	@Autowired
	public SessionRevoker(RefreshTokenService refreshTokenService, NotificationSseRegistry sseRegistry) {
		this(refreshTokenService, sseRegistry, Clock.systemUTC());
	}

	SessionRevoker(RefreshTokenService refreshTokenService, NotificationSseRegistry sseRegistry, Clock clock) {
		this.refreshTokenService = refreshTokenService;
		this.sseRegistry = sseRegistry;
		this.clock = clock;
	}

	/**
	 * Da chiamare dentro la transazione che salva le nuove credenziali.
	 *
	 * @param reason motivo di {@code SESSION_REVOKED}, ad esempio {@code PASSWORD_CHANGED}
	 */
	@Transactional
	public void revokeAll(AppUser user, String reason) {
		// troncato al secondo come l'iat del JWT: il token emesso subito dopo resta valido
		user.setCredentialsChangedAt(Instant.now(clock).truncatedTo(ChronoUnit.SECONDS));
		refreshTokenService.revokeAllSessions(user.getId());
		Long playerId = user.getId(); // Player condivide l'id con AppUser (@MapsId)
		AfterCommit.run(() -> sseRegistry.closeAll(playerId, reason));
	}
}
