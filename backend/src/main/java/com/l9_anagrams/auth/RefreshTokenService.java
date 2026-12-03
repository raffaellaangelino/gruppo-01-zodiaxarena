package com.l9_anagrams.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.auth.config.JwtProperties;
import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.entity.RefreshToken;

/**
 * Refresh token opachi (32 byte casuali, base64url) con rotazione e revoca.
 * Nel DB si salva solo l'hash SHA-256.
 */
@Service
public class RefreshTokenService {
	private static final int TOKEN_BYTES = 32;

	private final RefreshTokenRepo repo;
	private final AppUserRepo appUserRepo;
	private final Duration refreshTtl;
	private final Clock clock;
	private final SecureRandom random = new SecureRandom();

	@Autowired
	public RefreshTokenService(RefreshTokenRepo repo, AppUserRepo appUserRepo, JwtProperties props) {
		this(repo, appUserRepo, props, Clock.systemUTC());
	}

	RefreshTokenService(RefreshTokenRepo repo, AppUserRepo appUserRepo, JwtProperties props, Clock clock) {
		this.repo = repo;
		this.appUserRepo = appUserRepo;
		this.refreshTtl = props.refreshTtl();
		this.clock = clock;
	}

	/** Esito di {@link #rotate}: un risultato e non un'eccezione, così la revoca per riuso non va in rollback. */
	public sealed interface RotationResult permits Rotated, Rejected {
	}

	/** Token valido: il vecchio è revocato, {@code refreshToken} è il nuovo (in chiaro, per il cookie). */
	public record Rotated(Long userId, String email, String refreshToken) implements RotationResult {
	}

	/** Token assente, sconosciuto, scaduto o revocato. */
	public record Rejected() implements RotationResult {
	}

	/** Crea un nuovo refresh token per l'utente e restituisce il valore in chiaro. */
	@Transactional
	public String issue(Long userId) {
		return issue(appUserRepo.getReferenceById(userId));
	}

	private String issue(AppUser user) {
		byte[] bytes = new byte[TOKEN_BYTES];
		random.nextBytes(bytes);
		String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		Instant now = clock.instant();
		repo.save(new RefreshToken(user, hash(raw), now, now.plus(refreshTtl)));
		return raw;
	}

	/**
	 * Rotazione: revoca il token usato e ne emette uno nuovo. Se il token era già revocato
	 * (riuso, probabile furto) revoca tutti i refresh token dell'utente.
	 */
	@Transactional
	public RotationResult rotate(String raw) {
		if (raw == null || raw.isBlank()) {
			return new Rejected();
		}
		RefreshToken token = repo.findByTokenHash(hash(raw)).orElse(null);
		if (token == null) {
			return new Rejected();
		}
		Instant now = clock.instant();
		AppUser user = token.getAppUser();
		if (token.isRevoked()) {
			repo.revokeAllActive(user.getId(), now);
			return new Rejected();
		}
		if (token.isExpired(now)) {
			return new Rejected();
		}
		token.setRevokedAt(now);
		return new Rotated(user.getId(), user.getEmail(), issue(user));
	}

	/** Revoca il token se esiste ed è attivo. Idempotente. */
	@Transactional
	public void revoke(String raw) {
		if (raw == null || raw.isBlank()) {
			return;
		}
		repo.findByTokenHash(hash(raw))
				.filter(token -> !token.isRevoked())
				.ifPresent(token -> token.setRevokedAt(clock.instant()));
	}

	/**
	 * Chiude tutte le sessioni dell'utente (cambio di password o email, reset).
	 * I token si cancellano e non si revocano: un token revocato riusato da un altro dispositivo
	 * farebbe scattare la revoca per furto anche sulla sessione aperta subito dopo il cambio.
	 */
	@Transactional
	public void revokeAllSessions(Long userId) {
		repo.deleteAllByUser(userId);
	}

	/** Pulizia al login: cancella i token scaduti o revocati dell'utente (non c'è uno scheduler). */
	@Transactional
	public void purge(Long userId) {
		repo.deleteExpiredOrRevoked(userId, clock.instant());
	}

	static String hash(String raw) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.US_ASCII));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 not available", e);
		}
	}
}
