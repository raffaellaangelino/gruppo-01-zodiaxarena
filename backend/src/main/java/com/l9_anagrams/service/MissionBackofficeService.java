package com.l9_anagrams.service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.mission.MissionCreateRequestDto;
import com.l9_anagrams.dto.mission.MissionDefinitionDto;
import com.l9_anagrams.dto.mission.MissionUpdateRequestDto;
import com.l9_anagrams.entity.MissionDefinition;
import com.l9_anagrams.enums.MissionType;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.MissionDefinitionRepo;

/**
 * Backoffice delle missioni.
 *
 * <p>
 * Obiettivo, ricompensa, tipo e parametri di una missione esistente non si modificano (si disattiva
 * e se ne crea una nuova) e nessuna missione si cancella: {@code PlayerMissionProgress} punta all'id
 * della definizione.
 */
@Service
public class MissionBackofficeService {
	private final MissionDefinitionRepo missionRepo;
	private final BackofficeAuditLogger audit;

	public MissionBackofficeService(MissionDefinitionRepo missionRepo, BackofficeAuditLogger audit) {
		this.missionRepo = missionRepo;
		this.audit = audit;
	}

	/** Tutte le missioni, anche quelle disattivate, per periodo e ordine. */
	@Transactional(readOnly = true)
	public List<MissionDefinitionDto> list() {
		return missionRepo.findAllByOrderByPeriodAscSortOrderAscIdAsc().stream()
				.map(MissionDefinitionDto::from)
				.toList();
	}

	/**
	 * Crea una missione, attiva se non indicato.
	 *
	 * @throws ApiException      400 VALIDATION_ERROR se i parametri non sono coerenti col tipo o le date sono invertite
	 * @throws ConflictException 409 CONFLICT se il codice è già usato
	 */
	@Transactional
	public MissionDefinitionDto create(MissionCreateRequestDto request) {
		validate(request);
		if (missionRepo.existsByCode(request.code())) {
			throw new ConflictException(ApiErrorCode.CONFLICT, "Mission code already exists: " + request.code());
		}
		MissionDefinition mission = new MissionDefinition();
		mission.setCode(request.code());
		mission.setTitle(request.title().trim());
		mission.setPeriod(request.period());
		mission.setType(request.type());
		mission.setMaxRounds(request.maxRounds());
		mission.setMinPv(request.minPv());
		mission.setElement(request.element());
		mission.setTarget(request.target());
		mission.setReward(request.reward());
		mission.setActive(request.active() == null || request.active());
		mission.setValidFrom(request.validFrom());
		mission.setValidTo(request.validTo());
		mission.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
		MissionDefinition saved = missionRepo.save(mission);
		audit.record(BackofficeAuditLogger.Action.CREATE, BackofficeAuditLogger.Entity.MISSION, saved.getId(),
				"code=%s type=%s target=%d reward=%d active=%s".formatted(
						saved.getCode(), saved.getType(), saved.getTarget(), saved.getReward(), saved.isActive()));
		return MissionDefinitionDto.from(saved);
	}

	/**
	 * Cambia solo attivazione e date di validità; i campi assenti nella richiesta restano com'erano.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se la missione non esiste
	 * @throws ApiException              400 VALIDATION_ERROR se {@code validTo} è prima di {@code validFrom}
	 */
	@Transactional
	public MissionDefinitionDto update(Long id, MissionUpdateRequestDto request) {
		MissionDefinition mission = missionRepo.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Missione non trovata"));
		if (request.getActive() != null) {
			mission.setActive(request.getActive());
		}
		if (request.isValidFromSet()) {
			mission.setValidFrom(request.getValidFrom());
		}
		if (request.isValidToSet()) {
			mission.setValidTo(request.getValidTo());
		}
		Map<String, List<String>> errors = new LinkedHashMap<>();
		checkDates(mission.getValidFrom(), mission.getValidTo(), errors);
		throwIfAny(errors);
		MissionDefinition saved = missionRepo.save(mission);
		audit.record(BackofficeAuditLogger.Action.UPDATE, BackofficeAuditLogger.Entity.MISSION, id,
				"active=%s validFrom=%s validTo=%s".formatted(saved.isActive(), saved.getValidFrom(), saved.getValidTo()));
		return MissionDefinitionDto.from(saved);
	}

	/**
	 * Parametri coerenti con il tipo: quelli richiesti presenti e validi, gli altri assenti.
	 *
	 * @throws ApiException 400 VALIDATION_ERROR con gli errori per campo
	 */
	static void validate(MissionCreateRequestDto request) {
		Map<String, List<String>> errors = new LinkedHashMap<>();
		MissionType type = request.type();
		if (request.target() <= 0) {
			errors.put("target", List.of("must be greater than 0"));
		}
		if (request.reward() < 0) {
			errors.put("reward", List.of("must be 0 or more"));
		}
		checkParameter("maxRounds", request.maxRounds(), type == MissionType.WIN_WITHIN_ROUNDS, errors);
		checkParameter("minPv", request.minPv(), type == MissionType.WIN_WITH_MARGIN, errors);
		if (type == MissionType.WIN_WITH_ELEMENT && request.element() == null) {
			errors.put("element", List.of("is required for WIN_WITH_ELEMENT (FIRE, EARTH, AIR, WATER)"));
		} else if (type != MissionType.WIN_WITH_ELEMENT && request.element() != null) {
			errors.put("element", List.of("is only allowed for WIN_WITH_ELEMENT"));
		}
		checkDates(request.validFrom(), request.validTo(), errors);
		throwIfAny(errors);
	}

	private static void checkParameter(String name, Integer value, boolean required, Map<String, List<String>> errors) {
		if (required && (value == null || value <= 0)) {
			errors.put(name, List.of("is required and must be greater than 0"));
		} else if (!required && value != null) {
			errors.put(name, List.of("is not allowed for this mission type"));
		}
	}

	private static void checkDates(LocalDate from, LocalDate to, Map<String, List<String>> errors) {
		if (from != null && to != null && to.isBefore(from)) {
			errors.put("validTo", List.of("must not be before validFrom"));
		}
	}

	private static void throwIfAny(Map<String, List<String>> errors) {
		if (!errors.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, ApiErrorCode.VALIDATION_ERROR,
					"Request validation failed", errors);
		}
	}
}
