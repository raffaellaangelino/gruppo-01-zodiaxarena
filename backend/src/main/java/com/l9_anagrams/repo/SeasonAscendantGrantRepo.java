package com.l9_anagrams.repo;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.l9_anagrams.entity.SeasonAscendantGrant;

public interface SeasonAscendantGrantRepo extends JpaRepository<SeasonAscendantGrant, Long> {

	boolean existsByPlayerIdAndSeasonStart(Long playerId, LocalDate seasonStart);

	Optional<SeasonAscendantGrant> findByPlayerIdAndMatchId(Long playerId, Long matchId);
}
