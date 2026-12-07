package com.l9_anagrams.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.l9_anagrams.entity.PackOpening;

public interface PackOpeningRepo extends JpaRepository<PackOpening, Long> {

	@EntityGraph(attributePaths = { "pack", "cards", "cards.cardDefinition" })
	Optional<PackOpening> findByPlayerIdAndIdempotencyKey(Long playerId, String idempotencyKey);

	@EntityGraph(attributePaths = { "pack", "cards", "cards.cardDefinition" })
	Optional<PackOpening> findByIdAndPlayerId(Long id, Long playerId);

	Optional<PackOpening> findFirstByPlayerIdAndPackIdOrderByOpenedAtDesc(Long playerId, Long packId);

	boolean existsByPackId(Long packId);
}
