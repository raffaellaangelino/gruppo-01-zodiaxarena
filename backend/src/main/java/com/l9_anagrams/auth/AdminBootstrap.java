package com.l9_anagrams.auth;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.l9_anagrams.auth.config.AdminBootstrapProperties;
import com.l9_anagrams.auth.dto.AdminUserCreateRequestDto;
import com.l9_anagrams.enums.Role;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.service.BackofficeAuditLogger;
import com.l9_anagrams.service.BackofficeAuditLogger.Action;
import com.l9_anagrams.service.BackofficeAuditLogger.Entity;
import com.l9_anagrams.service.RegistrationService;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * Crea il primo admin all'avvio (B13): {@code POST /api/backoffice/admin-users} richiede già un admin.
 *
 * <p>
 * Agisce solo se le variabili {@code ADMIN_BOOTSTRAP_*} sono tutte valorizzate e nel database non esiste
 * ancora nessun account ADMIN: non è ripetibile, e una volta creato l'admin le variabili si possono
 * togliere. Usa la stessa registrazione di {@code POST /api/backoffice/admin-users} (account e giocatore
 * completi). Qualunque problema finisce nel log senza bloccare l'avvio; la password non viene mai
 * registrata.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {
	private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

	private final AdminBootstrapProperties properties;
	private final AppUserRepo appUserRepo;
	private final RegistrationService registrationService;
	private final Validator validator;
	private final BackofficeAuditLogger audit;

	public AdminBootstrap(
			AdminBootstrapProperties properties,
			AppUserRepo appUserRepo,
			RegistrationService registrationService,
			Validator validator,
			BackofficeAuditLogger audit) {
		this.properties = properties;
		this.appUserRepo = appUserRepo;
		this.registrationService = registrationService;
		this.validator = validator;
		this.audit = audit;
	}

	@Override
	public void run(ApplicationArguments args) {
		bootstrap();
	}

	/** Esito, per i test e per il log. */
	public enum Outcome {
		DISABLED, INCOMPLETE, ADMIN_ALREADY_PRESENT, INVALID, CONFLICT, CREATED
	}

	/** Mai un'eccezione: ogni problema diventa un esito e una riga di log. */
	public Outcome bootstrap() {
		if (properties.isPartial()) {
			log.warn("Admin bootstrap skipped: ADMIN_BOOTSTRAP_EMAIL, _PASSWORD, _NICKNAME and _BIRTH_DATE must all be set");
			return Outcome.INCOMPLETE;
		}
		if (!properties.isComplete()) {
			return Outcome.DISABLED;
		}
		if (appUserRepo.existsByRole(Role.ADMIN)) {
			log.info("Admin bootstrap skipped: an admin account already exists. "
					+ "The ADMIN_BOOTSTRAP_* variables can be removed from the environment");
			return Outcome.ADMIN_ALREADY_PRESENT;
		}

		LocalDate birthDate;
		try {
			birthDate = LocalDate.parse(properties.birthDate().trim());
		} catch (DateTimeParseException e) {
			log.error("Admin bootstrap failed: ADMIN_BOOTSTRAP_BIRTH_DATE must be an ISO date (yyyy-MM-dd)");
			return Outcome.INVALID;
		}
		AdminUserCreateRequestDto request = new AdminUserCreateRequestDto(
				properties.email().trim(), properties.password(), properties.nickname().trim(), birthDate);

		Set<ConstraintViolation<AdminUserCreateRequestDto>> violations = validator.validate(request);
		if (!violations.isEmpty()) {
			// Solo i nomi dei campi: il messaggio della password potrebbe citarne la lunghezza, non il valore
			log.error("Admin bootstrap failed: invalid fields {}", violations.stream()
					.map(violation -> violation.getPropertyPath().toString())
					.sorted()
					.collect(Collectors.toList()));
			return Outcome.INVALID;
		}

		try {
			RegistrationService.RegistrationResult result = registrationService.registerAdmin(request);
			audit.record(Action.CREATE, Entity.ADMIN_USER, result.player().appUserId(),
					"bootstrap nickName=" + result.player().nickName());
			log.warn("Admin bootstrap: created the first admin account {}. Change its password after the first login "
					+ "and remove ADMIN_BOOTSTRAP_PASSWORD from the environment", result.email());
			return Outcome.CREATED;
		} catch (ConflictException e) {
			log.error("Admin bootstrap failed: {} ({})", e.getMessage(), e.getCode());
			return Outcome.CONFLICT;
		} catch (IllegalArgumentException e) {
			log.error("Admin bootstrap failed: {}", e.getMessage());
			return Outcome.INVALID;
		}
	}
}
