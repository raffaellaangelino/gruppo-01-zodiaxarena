package com.l9_anagrams.auth;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.auth.config.PasswordResetProperties;
import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.entity.PasswordResetToken;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.service.AfterCommit;

/**
 * Recupero della password: un token monouso (32 byte casuali, base64url) inviato per email.
 *
 * <p>
 * Nel DB c'è solo l'hash SHA-256 del token.
 */
@Service
public class PasswordResetService {
	public static final String REVOKE_REASON = "PASSWORD_RESET";
	private static final int TOKEN_BYTES = 32;

	private final PasswordResetTokenRepo tokenRepo;
	private final AppUserRepo appUserRepo;
	private final PasswordEncoder passwordEncoder;
	private final PasswordResetMailer mailer;
	private final SessionRevoker sessionRevoker;
	private final PasswordResetProperties props;
	private final Clock clock;
	private final SecureRandom random = new SecureRandom();

	@Autowired
	public PasswordResetService(
			PasswordResetTokenRepo tokenRepo,
			AppUserRepo appUserRepo,
			PasswordEncoder passwordEncoder,
			PasswordResetMailer mailer,
			SessionRevoker sessionRevoker,
			PasswordResetProperties props) {
		this(tokenRepo, appUserRepo, passwordEncoder, mailer, sessionRevoker, props, Clock.systemUTC());
	}

	PasswordResetService(
			PasswordResetTokenRepo tokenRepo,
			AppUserRepo appUserRepo,
			PasswordEncoder passwordEncoder,
			PasswordResetMailer mailer,
			SessionRevoker sessionRevoker,
			PasswordResetProperties props,
			Clock clock) {
		this.tokenRepo = tokenRepo;
		this.appUserRepo = appUserRepo;
		this.passwordEncoder = passwordEncoder;
		this.mailer = mailer;
		this.sessionRevoker = sessionRevoker;
		this.props = props;
		this.clock = clock;
	}

	/**
	 * Se l'email appartiene a un utente, sostituisce i suoi token aperti con uno nuovo e lo invia
	 * dopo il commit. Se non esiste non fa nulla: chi chiama non deve poterlo capire.
	 *
	 * <p>
	 * Limiti (B19): per IP in {@link com.l9_anagrams.auth.ratelimit.IpRateLimitFilter}; per account, entro {@code cooldown} dall'ultima
	 * richiesta non parte nessuna email e il token già inviato resta valido. Così nessuno può
	 * riempire di email la casella di un altro né invalidare di continuo il suo link. Anche in
	 * questo caso la risposta non cambia (204).
	 */
	@Transactional
	public void request(String email) {
		String normalized = email.trim().toLowerCase(Locale.ROOT);
		appUserRepo.findByEmail(normalized).ifPresent(user -> {
			Instant now = clock.instant();
			if (tokenRepo.existsByAppUserIdAndCreatedAtAfter(user.getId(), now.minus(props.cooldown()))) {
				return;
			}
			tokenRepo.deleteAllByUser(user.getId());
			String raw = newToken();
			tokenRepo.save(new PasswordResetToken(user, RefreshTokenService.hash(raw), now, now.plus(props.ttl())));
			String to = user.getEmail();
			AfterCommit.run(() -> mailer.send(to, raw));
		});
	}

	/**
	 * Imposta la nuova password, cancella tutti i token di recupero dell'utente e chiude tutte le sessioni.
	 *
	 * @throws ApiException 400 RESET_TOKEN_INVALID se il token è sconosciuto, già usato o scaduto
	 */
	@Transactional
	public void confirm(String token, String newPassword) {
		PasswordResetToken resetToken = tokenRepo.findByTokenHash(RefreshTokenService.hash(token))
				.filter(t -> !t.isExpired(clock.instant()))
				.orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, ApiErrorCode.RESET_TOKEN_INVALID,
						"Reset token is invalid, expired or already used"));
		AppUser user = resetToken.getAppUser();
		user.setPasswordHash(passwordEncoder.encode(newPassword));
		// monouso: si cancellano questo e gli eventuali altri token dell'utente
		tokenRepo.deleteAllByUser(user.getId());
		sessionRevoker.revokeAll(user, REVOKE_REASON);
	}

	private String newToken() {
		byte[] bytes = new byte[TOKEN_BYTES];
		random.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}
