package com.l9_anagrams.integration.engine.mapper;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.integration.engine.dto.CreatureCardSnapshot;
import com.l9_anagrams.integration.engine.dto.DeckSnapshot;
import com.l9_anagrams.integration.engine.dto.DeckValidationResult;
import com.l9_anagrams.integration.engine.dto.EngineDeckValidationRequest;
import com.l9_anagrams.integration.engine.dto.EngineDeckValidationResponse;
import com.l9_anagrams.integration.engine.dto.EngineElement;
import com.l9_anagrams.integration.engine.dto.EngineGameRequest;
import com.l9_anagrams.integration.engine.dto.MatchParticipantSnapshot;
import com.l9_anagrams.integration.engine.dto.SignSnapshot;

@Component
public class EngineRequestMapper {
	public EngineGameRequest toEngineRequest(
			MatchParticipantSnapshot player1,
			MatchParticipantSnapshot player2,
			Optional<Long> seed) {
		Objects.requireNonNull(player1, "Player 1 snapshot is required");
		Objects.requireNonNull(player2, "Player 2 snapshot is required");

		return new EngineGameRequest(toEnginePlayer(player1), toEnginePlayer(player2), seed);
	}

	/** Il mazzo da validare con POST /api/validate-deck: senza Dio, che non fa parte del mazzo. */
	public EngineDeckValidationRequest toEngineDeckRequest(DeckSnapshot deck) {
		Objects.requireNonNull(deck, "Deck snapshot is required");
		return new EngineDeckValidationRequest(toEngineAscendant(deck), toEngineCards(deck));
	}

	/** Dalla risposta dell'engine al vocabolario del backend (ARIA -> AIR, ...). */
	public DeckValidationResult toDeckValidationResult(EngineDeckValidationResponse response) {
		List<DeckValidationResult.DeckRuleProblem> problems = response.problems() == null
				? List.of()
				: response.problems().stream()
						.map(problem -> new DeckValidationResult.DeckRuleProblem(
								problem.rule(),
								problem.code(),
								problem.element() == null ? null : toSignType(problem.element()),
								problem.planet()))
						.toList();

		Map<SignType, Integer> balance = new EnumMap<>(SignType.class);
		for (SignType type : SignType.values()) {
			balance.put(type, 0);
		}
		if (response.elementBalance() != null) {
			response.elementBalance().forEach((element, count) -> balance.put(toSignType(element), count));
		}
		return new DeckValidationResult(response.valid(), problems, balance);
	}

	private EngineGameRequest.EnginePlayer toEnginePlayer(MatchParticipantSnapshot participant) {
		return new EngineGameRequest.EnginePlayer(
				participant.player().god(), toEngineAscendant(participant.deck()), toEngineCards(participant.deck()));
	}

	private Optional<EngineGameRequest.EngineAscendant> toEngineAscendant(DeckSnapshot deck) {
		return deck.ascendant()
				.map(value -> new EngineGameRequest.EngineAscendant(toEngineSign(value.sign())));
	}

	private List<EngineGameRequest.EngineCard> toEngineCards(DeckSnapshot deck) {
		return deck.cards().stream()
				.map(this::toEngineCard)
				.toList();
	}

	private EngineGameRequest.EngineCard toEngineCard(CreatureCardSnapshot card) {
		return new EngineGameRequest.EngineCard(
				toEngineSign(card.sign()),
				new EngineGameRequest.EnginePlanet(
						card.planet().name(), card.planet().attackBonus(), card.planet().defenseBonus()),
				card.house());
	}

	private EngineGameRequest.EngineSign toEngineSign(SignSnapshot sign) {
		return new EngineGameRequest.EngineSign(
				sign.name(), toEngineElement(sign.element()), sign.attack(), sign.defense());
	}

	private EngineElement toEngineElement(SignType element) {
		return switch (element) {
			case WATER -> EngineElement.ACQUA;
			case FIRE -> EngineElement.FUOCO;
			case EARTH -> EngineElement.TERRA;
			case AIR -> EngineElement.ARIA;
		};
	}

	private SignType toSignType(EngineElement element) {
		return switch (element) {
			case ACQUA -> SignType.WATER;
			case FUOCO -> SignType.FIRE;
			case TERRA -> SignType.EARTH;
			case ARIA -> SignType.AIR;
		};
	}
}
