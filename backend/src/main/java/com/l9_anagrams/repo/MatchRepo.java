package com.l9_anagrams.repo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.Match;
import com.l9_anagrams.enums.MatchOutcome;

public interface MatchRepo extends JpaRepository<Match, Long> {

	/** La partita solo se chi la chiede è uno dei due giocatori (altrimenti vuoto → 404). */
	@Query("""
			select m from Match m
			join fetch m.challenge
			join fetch m.challenger
			join fetch m.challenged
			join fetch m.challengerDeckSnapshot
			join fetch m.challengedDeckSnapshot
			where m.id = :id and (m.challenger.id = :playerId or m.challenged.id = :playerId)
			""")
	Optional<Match> findByIdAndParticipant(@Param("id") Long id, @Param("playerId") Long playerId);

	/**
	 * Storico (§8.1): partite READY del giocatore, dalla più recente, con chiave (completedAt, id) per un
	 * cursore stabile anche a parità di timestamp. I filtri si applicano prima del limite (pageable).
	 *
	 * @param filterOpponent false = qualunque avversario
	 * @param filterOutcome  false = qualunque esito; altrimenti l'esito da cercare se il giocatore è lo
	 *                       sfidante (asChallenger) o lo sfidato (asChallenged)
	 * @param hasCursor      false = prima pagina (cursorAt e cursorId ignorati)
	 */
	@Query("""
			select m from Match m
			join fetch m.challenge
			join fetch m.challenger
			join fetch m.challenged
			where m.status = com.l9_anagrams.enums.MatchStatus.READY
			and (m.challenger.id = :playerId or m.challenged.id = :playerId)
			and (:filterOpponent = false
				or (m.challenger.id = :playerId and m.challenged.id = :opponentId)
				or (m.challenged.id = :playerId and m.challenger.id = :opponentId))
			and (:filterOutcome = false
				or (m.challenger.id = :playerId and m.outcome = :asChallenger)
				or (m.challenged.id = :playerId and m.outcome = :asChallenged))
			and (:hasCursor = false
				or m.completedAt < :cursorAt
				or (m.completedAt = :cursorAt and m.id < :cursorId))
			order by m.completedAt desc, m.id desc
			""")
	List<Match> findHistory(
			@Param("playerId") Long playerId,
			@Param("filterOpponent") boolean filterOpponent,
			@Param("opponentId") Long opponentId,
			@Param("filterOutcome") boolean filterOutcome,
			@Param("asChallenger") MatchOutcome asChallenger,
			@Param("asChallenged") MatchOutcome asChallenged,
			@Param("hasCursor") boolean hasCursor,
			@Param("cursorAt") LocalDateTime cursorAt,
			@Param("cursorId") Long cursorId,
			Pageable page);

	/** pending.replays (§3.1): partite READY che il giocatore non ha ancora segnato come viste, da entrambi i lati. */
	@Query("""
			select count(m) from Match m
			where m.status = com.l9_anagrams.enums.MatchStatus.READY
			and ((m.challenger.id = :playerId and m.challenge.challengerReadAt is null)
				or (m.challenged.id = :playerId and m.challenge.challengedReadAt is null))
			""")
	long countUnseenReady(@Param("playerId") Long playerId);

	/** Partite READY per esito tra uno sfidante e uno sfidato: righe [MatchOutcome, Long]. */
	@Query("""
			select m.outcome, count(m) from Match m
			where m.status = com.l9_anagrams.enums.MatchStatus.READY
			and m.challenger.id = :challengerId and m.challenged.id = :challengedId
			group by m.outcome
			""")
	List<Object[]> countOutcomesBetween(@Param("challengerId") Long challengerId, @Param("challengedId") Long challengedId);

	/** Partite READY per esito in cui il giocatore è lo sfidante: righe [MatchOutcome, Long]. */
	@Query("""
			select m.outcome, count(m) from Match m
			where m.status = com.l9_anagrams.enums.MatchStatus.READY and m.challenger.id = :playerId
			group by m.outcome
			""")
	List<Object[]> countOutcomesAsChallenger(@Param("playerId") Long playerId);

	/** Partite READY per esito in cui il giocatore è lo sfidato: righe [MatchOutcome, Long]. */
	@Query("""
			select m.outcome, count(m) from Match m
			where m.status = com.l9_anagrams.enums.MatchStatus.READY and m.challenged.id = :playerId
			group by m.outcome
			""")
	List<Object[]> countOutcomesAsChallenged(@Param("playerId") Long playerId);

	/** true se i due hanno giocato almeno una partita READY, in un verso o nell'altro (PlayerRef.faced). */
	@Query("""
			select count(m) > 0 from Match m
			where m.status = com.l9_anagrams.enums.MatchStatus.READY
			and ((m.challenger.id = :a and m.challenged.id = :b) or (m.challenger.id = :b and m.challenged.id = :a))
			""")
	boolean existsReadyBetween(@Param("a") Long a, @Param("b") Long b);

	/**
	 * Avversari recenti (§10.2): per ogni avversario, l'ultima partita READY con il giocatore.
	 * Righe [Player avversario, LocalDateTime ultima completedAt, Long ultimo id], dalla più recente.
	 */
	@Query("""
			select p, max(m.completedAt), max(m.id) from Match m
			join Player p on p.id = case when m.challenger.id = :playerId then m.challenged.id else m.challenger.id end
			where m.status = com.l9_anagrams.enums.MatchStatus.READY
			and (m.challenger.id = :playerId or m.challenged.id = :playerId)
			and p.id <> :playerId
			group by p
			order by max(m.completedAt) desc, max(m.id) desc
			""")
	List<Object[]> findRecentOpponents(@Param("playerId") Long playerId, Pageable page);
}
