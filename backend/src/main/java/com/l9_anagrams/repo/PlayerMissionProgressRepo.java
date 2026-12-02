package com.l9_anagrams.repo;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.l9_anagrams.entity.PlayerMissionProgress;

public interface PlayerMissionProgressRepo extends JpaRepository<PlayerMissionProgress, Long> {

	Optional<PlayerMissionProgress> findByPlayerIdAndMissionIdAndPeriodStart(Long playerId, Long missionId,
			LocalDate periodStart);

	/** Avanzamenti del giocatore nei periodi in corso (inizio giorno, settimana, mese). */
	@EntityGraph(attributePaths = { "mission" })
	List<PlayerMissionProgress> findByPlayerIdAndPeriodStartIn(Long playerId, Collection<LocalDate> periodStarts);

	/** Missioni completate da quella partita (esito in GET /api/matches/{id}). */
	@EntityGraph(attributePaths = { "mission" })
	List<PlayerMissionProgress> findByPlayerIdAndCompletedByMatchId(Long playerId, Long matchId);
}
