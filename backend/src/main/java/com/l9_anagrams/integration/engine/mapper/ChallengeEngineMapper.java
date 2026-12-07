package com.l9_anagrams.integration.engine.mapper;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.l9_anagrams.entity.ChallengeDeckSnapshot;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.integration.engine.dto.AscendantSnapshot;
import com.l9_anagrams.integration.engine.dto.CreatureCardSnapshot;
import com.l9_anagrams.integration.engine.dto.DeckSnapshot;
import com.l9_anagrams.integration.engine.dto.MatchParticipantSnapshot;
import com.l9_anagrams.integration.engine.dto.PlayerSnapshot;

/** Dagli snapshot salvati di una sfida al partecipante da inviare all'engine. */
@Component
public class ChallengeEngineMapper {
	private final DeckSnapshotMapper deckSnapshotMapper;

	public ChallengeEngineMapper(DeckSnapshotMapper deckSnapshotMapper) {
		this.deckSnapshotMapper = deckSnapshotMapper;
	}

	/**
	 * Il partecipante con il mazzo fotografato all'invio o all'accettazione (D-015), non quello attuale.
	 *
	 * <p>
	 * Le carte vanno nell'ordine di {@code position}, così la stessa sfida si rigioca uguale.
	 */
	public MatchParticipantSnapshot toParticipant(Player player, ChallengeDeckSnapshot snapshot) {
		Optional<AscendantSnapshot> ascendant = Optional.ofNullable(snapshot.getAscendantCardDefinition())
				.map(deckSnapshotMapper::toAscendant);

		List<CreatureCardSnapshot> cards = snapshot.getCardSnapshots().stream()
				.sorted(Comparator.comparingInt(c -> c.getPosition()))
				.map(card -> deckSnapshotMapper.toCreatureCard(card.getCardDefinition()))
				.toList();

		return new MatchParticipantSnapshot(
				new PlayerSnapshot(player.getGod()),
				new DeckSnapshot(ascendant, cards));
	}
}
