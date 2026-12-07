package com.l9_anagrams.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.PlanetTier;

public interface CardDefinitionRepo extends JpaRepository<CardDefinition, Long> {
	@EntityGraph(attributePaths = { "sign", "planet" })
	List<CardDefinition> findAll();

	@EntityGraph(attributePaths = { "sign", "planet" })
	Optional<CardDefinition> findById(Long id);

	@EntityGraph(attributePaths = { "sign", "planet" })
	List<CardDefinition> findAllById(Iterable<Long> ids);

	@EntityGraph(attributePaths = { "sign", "planet" })
	List<CardDefinition> findByType(CardType type);

	@EntityGraph(attributePaths = { "sign", "planet" })
	List<CardDefinition> findByTypeAndPlanetTier(CardType type, PlanetTier tier);

	@EntityGraph(attributePaths = { "sign", "planet" })
	Optional<CardDefinition> findByPlanetIdAndSignId(Long planetId, Long signId);

	@EntityGraph(attributePaths = { "sign" })
	Optional<CardDefinition> findBySignIdAndPlanetIsNull(Long signId);

	boolean existsByPlanetIdAndSignId(Long planetId, Long signId);

	@EntityGraph(attributePaths = { "sign", "planet" })
	List<CardDefinition> findByActiveTrue();

	@EntityGraph(attributePaths = { "sign", "planet" })
	List<CardDefinition> findByActive(boolean active);
}
