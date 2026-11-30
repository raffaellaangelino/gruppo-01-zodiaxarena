package com.l9_anagrams.integration.engine.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.enums.House;
import com.l9_anagrams.integration.engine.dto.AscendantSnapshot;
import com.l9_anagrams.integration.engine.dto.CreatureCardSnapshot;
import com.l9_anagrams.integration.engine.dto.DeckSnapshot;
import com.l9_anagrams.integration.engine.dto.DeckValidationResult;
import com.l9_anagrams.integration.engine.dto.DeckValidationResult.DeckRuleProblem;
import com.l9_anagrams.integration.engine.dto.EngineDeckValidationRequest;
import com.l9_anagrams.integration.engine.dto.EngineDeckValidationResponse;
import com.l9_anagrams.integration.engine.dto.EngineDeckValidationResponse.EngineDeckProblem;
import com.l9_anagrams.integration.engine.dto.EngineElement;
import com.l9_anagrams.integration.engine.dto.EngineGameRequest;
import com.l9_anagrams.integration.engine.dto.MatchParticipantSnapshot;
import com.l9_anagrams.integration.engine.dto.PlanetSnapshot;
import com.l9_anagrams.integration.engine.dto.PlayerSnapshot;
import com.l9_anagrams.integration.engine.dto.SignSnapshot;

class EngineRequestMapperTest {
	private final EngineRequestMapper mapper = new EngineRequestMapper();

	@Test
	void mapsParticipantsToEngineVocabularyAndForwardsOptionalSeed() {
		MatchParticipantSnapshot player1 = participant(
				Optional.of(new AscendantSnapshot(sign("Gemelli", SignType.AIR))),
				List.of(creature("Ariete", SignType.FIRE, "Sole", House.I)));
		MatchParticipantSnapshot player2 = participant(
				Optional.empty(),
				List.of(creature("Cancro", SignType.WATER, "Luna", House.I)));

		EngineGameRequest request = mapper.toEngineRequest(player1, player2, Optional.of(123L));

		assertEquals(God.ERA, request.player1().god());
		assertEquals(EngineElement.ARIA, request.player1().ascendant().orElseThrow().sign().element());
		assertEquals(EngineElement.FUOCO, request.player1().cards().get(0).sign().element());
		assertEquals(House.I, request.player1().cards().get(0).house());
		assertEquals(EngineElement.ACQUA, request.player2().cards().get(0).sign().element());
		assertTrue(request.player2().ascendant().isEmpty());
		assertEquals(123L, request.seed().orElseThrow());
	}

	@Test
	void rejectsCreatureSnapshotsWithoutAHouse() {
		assertThrows(NullPointerException.class,
				() -> new CreatureCardSnapshot(sign("Ariete", SignType.FIRE), planet("Sole"), null));
	}

	@Test
	void mapsDeckSnapshotToValidationRequestWithoutGod() {
		DeckSnapshot deck = new DeckSnapshot(
				Optional.of(new AscendantSnapshot(sign("Gemelli", SignType.AIR))),
				List.of(creature("Ariete", SignType.FIRE, "Sole", House.I)));

		EngineDeckValidationRequest request = mapper.toEngineDeckRequest(deck);

		assertEquals(EngineElement.ARIA, request.ascendant().orElseThrow().sign().element());
		assertEquals(1, request.cards().size());
		assertEquals(EngineElement.FUOCO, request.cards().get(0).sign().element());
		assertEquals("Sole", request.cards().get(0).planet().name());
		assertEquals(House.I, request.cards().get(0).house());
	}

	@Test
	void mapsValidationResponseToBackendVocabulary() {
		Map<EngineElement, Integer> balance = new EnumMap<>(EngineElement.class);
		balance.put(EngineElement.ACQUA, 2);
		balance.put(EngineElement.FUOCO, 4);
		balance.put(EngineElement.TERRA, 1);
		balance.put(EngineElement.ARIA, 0);
		EngineDeckValidationResponse response = new EngineDeckValidationResponse(false, List.of(
				new EngineDeckProblem("V4", "PLANET_DUPLICATE", null, "SOLE"),
				new EngineDeckProblem("V8", "ELEMENT_EXCESS", EngineElement.FUOCO, null),
				new EngineDeckProblem("V8", "ELEMENT_MISSING", EngineElement.ARIA, null)), balance);

		DeckValidationResult result = mapper.toDeckValidationResult(response);

		assertFalse(result.valid());
		assertEquals(List.of(
				new DeckRuleProblem("V4", "PLANET_DUPLICATE", null, "SOLE"),
				new DeckRuleProblem("V8", "ELEMENT_EXCESS", SignType.FIRE, null),
				new DeckRuleProblem("V8", "ELEMENT_MISSING", SignType.AIR, null)),
				result.problems());
		assertEquals(Map.of(SignType.WATER, 2, SignType.FIRE, 4, SignType.EARTH, 1, SignType.AIR, 0),
				result.elementBalance());
	}

	@Test
	void missingFieldsInValidationResponseBecomeEmpty() {
		DeckValidationResult result = mapper.toDeckValidationResult(
				new EngineDeckValidationResponse(true, null, null));

		assertTrue(result.valid());
		assertTrue(result.problems().isEmpty());
		assertEquals(Map.of(SignType.WATER, 0, SignType.FIRE, 0, SignType.EARTH, 0, SignType.AIR, 0),
				result.elementBalance());
	}

	private static MatchParticipantSnapshot participant(
			Optional<AscendantSnapshot> ascendant,
			List<CreatureCardSnapshot> cards) {
		return new MatchParticipantSnapshot(
				new PlayerSnapshot(God.ERA), new DeckSnapshot(ascendant, cards));
	}

	private static CreatureCardSnapshot creature(String name, SignType element, String planet, House house) {
		return new CreatureCardSnapshot(sign(name, element), planet(planet), house);
	}

	private static SignSnapshot sign(String name, SignType element) {
		return new SignSnapshot(name, element, 10, 10);
	}

	private static PlanetSnapshot planet(String name) {
		return new PlanetSnapshot(name, 5, 6);
	}
}