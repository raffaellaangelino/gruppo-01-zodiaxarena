package com.l9_anagrams.repo;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.CreditTransaction;
import com.l9_anagrams.entity.Match;

public interface CreditTransactionRepo extends JpaRepository<CreditTransaction, Long> {

	/** Sfide premiate al giocatore in {@code [from, to)}, contate dalle transazioni {@code CHALLENGE}. */
	@Query("""
			select count(t) from CreditTransaction t
			where t.player.id = :playerId
			and t.reason = com.l9_anagrams.enums.CreditReason.CHALLENGE
			and t.createdAt >= :from and t.createdAt < :to
			""")
	long countRewardedChallenges(@Param("playerId") Long playerId, @Param("from") Instant from, @Param("to") Instant to);

	/** Come {@link #countRewardedChallenges}, solo contro {@code opponentId}, chiunque dei due abbia lanciato la sfida. */
	@Query("""
			select count(t) from CreditTransaction t join t.match m
			where t.player.id = :playerId
			and t.reason = com.l9_anagrams.enums.CreditReason.CHALLENGE
			and t.createdAt >= :from and t.createdAt < :to
			and (m.challenger.id = :opponentId or m.challenged.id = :opponentId)
			""")
	long countRewardedAgainst(@Param("playerId") Long playerId, @Param("opponentId") Long opponentId,
			@Param("from") Instant from, @Param("to") Instant to);

	/** Partite premiate al giocatore in {@code [from, to)}, con i due giocatori già caricati (per {@code DISTINCT_OPPONENTS}). */
	@Query("""
			select m from CreditTransaction t join t.match m
			join fetch m.challenger join fetch m.challenged
			where t.player.id = :playerId
			and t.reason = com.l9_anagrams.enums.CreditReason.CHALLENGE
			and t.createdAt >= :from and t.createdAt < :to
			""")
	List<Match> findRewardedMatches(@Param("playerId") Long playerId, @Param("from") Instant from, @Param("to") Instant to);

	Optional<CreditTransaction> findByPlayerIdAndMatchId(Long playerId, Long matchId);

	/** Quali di queste partite sono state premiate al giocatore: una sola query per tutta la lista delle sfide. */
	@Query("""
			select t.match.id from CreditTransaction t
			where t.player.id = :playerId and t.match.id in :matchIds
			""")
	List<Long> findRewardedMatchIds(@Param("playerId") Long playerId, @Param("matchIds") Collection<Long> matchIds);
}
