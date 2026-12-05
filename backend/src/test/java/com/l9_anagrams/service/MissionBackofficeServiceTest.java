package com.l9_anagrams.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.l9_anagrams.dto.mission.MissionCreateRequestDto;
import com.l9_anagrams.dto.mission.MissionDefinitionDto;
import com.l9_anagrams.dto.mission.MissionUpdateRequestDto;
import com.l9_anagrams.entity.MissionDefinition;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.MissionPeriod;
import com.l9_anagrams.enums.MissionType;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.repo.MissionDefinitionRepo;

/** Backoffice: parametri validati in base al tipo, PATCH solo su active e validità. */
class MissionBackofficeServiceTest {

	private final MissionDefinitionRepo missionRepo = mock(MissionDefinitionRepo.class);
	private final MissionBackofficeService service = new MissionBackofficeService(missionRepo, new BackofficeAuditLogger());

	@Test
	void createsAValidMission() {
		when(missionRepo.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

		MissionDefinitionDto dto = service.create(request(MissionType.WIN_WITH_ELEMENT, null, null, SignType.FIRE, 3));

		assertEquals(SignType.FIRE, dto.element());
		assertTrue(dto.active());
		assertEquals(0, dto.sortOrder());
	}

	@Test
	void rejectsParametersThatDoNotMatchTheType() {
		assertBadRequest(request(MissionType.WIN_WITH_ELEMENT, null, null, null, 3), "element");
		assertBadRequest(request(MissionType.WIN_CHALLENGES, null, null, SignType.FIRE, 3), "element");
		assertBadRequest(request(MissionType.WIN_WITHIN_ROUNDS, null, null, null, 3), "maxRounds");
		assertBadRequest(request(MissionType.WIN_WITHIN_ROUNDS, 0, null, null, 3), "maxRounds");
		assertBadRequest(request(MissionType.WIN_WITH_MARGIN, null, null, null, 3), "minPv");
		assertBadRequest(request(MissionType.WIN_CHALLENGES, 10, null, null, 3), "maxRounds");
		assertBadRequest(request(MissionType.WIN_CHALLENGES, null, null, null, 0), "target");
		verify(missionRepo, never()).save(any());
	}

	@Test
	void rejectsADuplicateCode() {
		when(missionRepo.existsByCode("W_TEST")).thenReturn(true);

		assertThrows(ConflictException.class,
				() -> service.create(request(MissionType.WIN_CHALLENGES, null, null, null, 3)));
	}

	@Test
	void patchChangesOnlyTheGivenFields() {
		MissionDefinition mission = new MissionDefinition();
		mission.setId(1L);
		mission.setType(MissionType.WIN_CHALLENGES);
		mission.setTarget(3);
		mission.setReward(10);
		mission.setValidFrom(LocalDate.of(2026, 12, 1));
		when(missionRepo.findById(1L)).thenReturn(Optional.of(mission));
		when(missionRepo.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

		MissionUpdateRequestDto deactivate = new MissionUpdateRequestDto();
		deactivate.setActive(false);
		MissionDefinitionDto dto = service.update(1L, deactivate);
		assertFalse(dto.active());
		assertEquals(LocalDate.of(2026, 12, 1), dto.validFrom()); // assente: invariato

		MissionUpdateRequestDto clear = new MissionUpdateRequestDto();
		clear.setValidFrom(null); // null esplicito: niente limite
		dto = service.update(1L, clear);
		assertNull(dto.validFrom());
		assertFalse(dto.active());
		assertEquals(3, dto.target());
		assertEquals(10, dto.reward());
	}

	@Test
	void patchRejectsAnEndBeforeTheStart() {
		MissionDefinition mission = new MissionDefinition();
		mission.setValidFrom(LocalDate.of(2026, 12, 10));
		when(missionRepo.findById(1L)).thenReturn(Optional.of(mission));
		MissionUpdateRequestDto request = new MissionUpdateRequestDto();
		request.setValidTo(LocalDate.of(2026, 12, 1));

		ApiException error = assertThrows(ApiException.class, () -> service.update(1L, request));
		assertTrue(error.getDetails().containsKey("validTo"));
	}

	private void assertBadRequest(MissionCreateRequestDto request, String field) {
		ApiException error = assertThrows(ApiException.class, () -> service.create(request));
		assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
		assertTrue(error.getDetails().containsKey(field), () -> field + " not in " + error.getDetails());
	}

	private static MissionCreateRequestDto request(MissionType type, Integer maxRounds, Integer minPv,
			SignType element, int target) {
		return new MissionCreateRequestDto("W_TEST", "Test", MissionPeriod.WEEKLY, type, maxRounds, minPv, element,
				target, 10, null, null, null, null);
	}
}
