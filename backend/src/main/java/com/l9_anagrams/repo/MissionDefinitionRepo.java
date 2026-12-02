package com.l9_anagrams.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.l9_anagrams.entity.MissionDefinition;

public interface MissionDefinitionRepo extends JpaRepository<MissionDefinition, Long> {

	/** Le missioni attive; la validità (validFrom/validTo) si controlla con isAvailableOn. */
	List<MissionDefinition> findByActiveTrueOrderBySortOrderAscIdAsc();

	/** Tutte le definizioni, per il backoffice. */
	List<MissionDefinition> findAllByOrderByPeriodAscSortOrderAscIdAsc();

	boolean existsByCode(String code);
}
