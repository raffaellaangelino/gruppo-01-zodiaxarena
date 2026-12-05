package com.l9_anagrams.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.l9_anagrams.entity.NatalChart;

public interface NatalChartRepo extends JpaRepository<NatalChart, Long> {

	Optional<NatalChart> findByPlayerId(Long playerId);

	boolean existsByPlayerId(Long playerId);
}
