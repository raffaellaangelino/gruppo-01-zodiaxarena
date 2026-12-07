package com.l9_anagrams.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.l9_anagrams.entity.MissionDefinition;

public interface MissionDefinitionRepo extends JpaRepository<MissionDefinition, Long> {

	List<MissionDefinition> findByActiveTrueOrderBySortOrderAscIdAsc();

	List<MissionDefinition> findAllByOrderByPeriodAscSortOrderAscIdAsc();

	boolean existsByCode(String code);
}
