package com.l9_anagrams.auth;

import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;

/**
 * Cambio di password ed email dell'utente autenticato (B12).
 *
 * <p>
 * Entrambe le operazioni chiedono la password attuale e chiudono tutte le sessioni
 * dell'utente: il controller ne apre subito una nuova per chi ha fatto il cambio.
 */
@Service
public class AccountService {
	public static final String PASSWORD_CHANGED = "PASSWORD_CHANGED";
	public static final String EMAIL_CHANGED = "EMAIL_CHANGED";

	private final AppUserRepo appUserRepo;
	private final PasswordEncoder passwordEncoder;
	private final SessionRevoker sessionRevoker;

	public AccountService(AppUserRepo appUserRepo, PasswordEncoder passwordEncoder, SessionRevoker sessionRevoker) {
		this.appUserRepo = appUserRepo;
		this.passwordEncoder = passwordEncoder;
		this.sessionRevoker = sessionRevoker;
	}

	/**
	 * Cambia la password e chiude tutte le sessioni con motivo {@code PASSWORD_CHANGED}.
	 *
	 * @param userId da {@code AppUserPrincipal.userId()}, mai dal body
	 * @return l'email dell'utente, per aprire la nuova sessione
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se l'utente non esiste
	 * @throws ApiException              422 WRONG_PASSWORD se la password attuale è sbagliata
	 */
	@Transactional
	public String changePassword(Long userId, String currentPassword, String newPassword) {
		AppUser user = verifiedUser(userId, currentPassword);
		user.setPasswordHash(passwordEncoder.encode(newPassword));
		sessionRevoker.revokeAll(user, PASSWORD_CHANGED);
		return user.getEmail();
	}

	/**
	 * Cambia l'email senza inviare conferme. Se è uguale a quella attuale non cambia nulla.
	 *
	 * @param userId   da {@code AppUserPrincipal.userId()}, mai dal body
	 * @param password password attuale in chiaro, solo per la verifica
	 * @return la nuova email, subject del nuovo access token
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se l'utente non esiste
	 * @throws ApiException              422 WRONG_PASSWORD se la password è sbagliata
	 * @throws ConflictException         409 EMAIL_TAKEN se l'email è di un altro utente
	 */
	@Transactional
	public String changeEmail(Long userId, String newEmail, String password) {
		AppUser user = verifiedUser(userId, password);
		String email = newEmail.trim().toLowerCase(Locale.ROOT);
		if (email.equalsIgnoreCase(user.getEmail())) {
			return user.getEmail();
		}
		if (appUserRepo.existsByEmailIgnoreCase(email)) {
			throw emailTaken();
		}
		user.setEmail(email);
		try {
			appUserRepo.saveAndFlush(user);
		} catch (DataIntegrityViolationException e) {
			throw emailTaken();
		}
		sessionRevoker.revokeAll(user, EMAIL_CHANGED);
		return email;
	}

	/** Utente con la password verificata. */
	private AppUser verifiedUser(Long userId, String password) {
		AppUser user = appUserRepo.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		if (!passwordEncoder.matches(password, user.getPasswordHash())) {
			throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ApiErrorCode.WRONG_PASSWORD,
					"Current password is wrong");
		}
		return user;
	}

	private static ConflictException emailTaken() {
		return new ConflictException(ApiErrorCode.EMAIL_TAKEN, "Email already registered");
	}
}
