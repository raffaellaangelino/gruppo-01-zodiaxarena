package com.l9_anagrams.integration.engine.mapper;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.integration.engine.dto.AscendantSnapshot;
import com.l9_anagrams.integration.engine.dto.CreatureCardSnapshot;
import com.l9_anagrams.integration.engine.dto.DeckSnapshot;
import com.l9_anagrams.integration.engine.dto.PlanetSnapshot;
import com.l9_anagrams.integration.engine.dto.SignSnapshot;

/** Dalle carte del catalogo agli snapshot inviati all'engine. */
@Component
public class DeckSnapshotMapper {

	/**
	 * Il mazzo salvato, da validare. Le carte sono ordinate per id della copia, così la stessa
	 * richiesta produce sempre la stessa risposta.
	 *
	 * <p>
	 * Solo le creature con pianeta diventano carte di gioco: una carta di altro tipo non si può
	 * rappresentare nell'engine. Il salvataggio non la ammette; se un mazzo salvato in passato
	 * ne contiene una, viene esclusa e l'engine segnala il mazzo come incompleto (V3, V4).
	 * </p>
	 */
	public DeckSnapshot toSnapshot(Deck deck) {
		Optional<AscendantSnapshot> ascendant = Optional.ofNullable(deck.getAscendant())
				.map(PlayerCard::getCardDefinition)
				.map(this::toAscendant);
		List<CreatureCardSnapshot> cards = deck.getPlayerCards().stream()
				.sorted(Comparator.comparing(PlayerCard::getId))
				.map(PlayerCard::getCardDefinition)
				.filter(DeckSnapshotMapper::isCreature)
				.map(this::toCreatureCard)
				.toList();
		return new DeckSnapshot(ascendant, cards);
	}

	public AscendantSnapshot toAscendant(CardDefinition definition) {
		return new AscendantSnapshot(toSign(definition));
	}

	public CreatureCardSnapshot toCreatureCard(CardDefinition definition) {
		return new CreatureCardSnapshot(
				toSign(definition),
				new PlanetSnapshot(
						definition.getPlanet().getName(),
						definition.getPlanet().getAtk(),
						definition.getPlanet().getDef()),
				definition.getHouse());
	}

	public SignSnapshot toSign(CardDefinition definition) {
		return new SignSnapshot(
				definition.getSign().getName(),
				definition.getSign().getType(),
				definition.getSign().getAtk(),
				definition.getSign().getDef());
	}

	private static boolean isCreature(CardDefinition definition) {
		return definition.getType() == CardType.CREATURE && definition.getPlanet() != null;
	}
}
