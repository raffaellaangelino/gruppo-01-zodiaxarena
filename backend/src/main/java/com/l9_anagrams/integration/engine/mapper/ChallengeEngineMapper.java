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

@Component
public class ChallengeEngineMapper {
	private final DeckSnapshotMapper deckSnapshotMapper;

	public ChallengeEngineMapper(DeckSnapshotMapper deckSnapshotMapper) {
		this.deckSnapshotMapper = deckSnapshotMapper;
	}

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
