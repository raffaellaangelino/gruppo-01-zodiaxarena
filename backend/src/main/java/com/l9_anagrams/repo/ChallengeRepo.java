package com.l9_anagrams.repo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.enums.ChallengeStatus;

import jakarta.persistence.LockModeType;

public interface ChallengeRepo extends JpaRepository<Challenge, Long> {
	Optional<Challenge> findByIdAndChallengerId(Long id, Long challengerId);
	Optional<Challenge> findByIdAndChallengedId(Long id, Long challengedId);

	/** La sfida bloccata in scrittura, per la scadenza (B3). */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Challenge c where c.id = :id")
	Optional<Challenge> findByIdForUpdate(@Param("id") Long id);

	/** La sfida ricevuta, bloccata in scrittura: l'accettazione non corre in parallelo con la scadenza. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Challenge c where c.id = :id and c.challenged.id = :challengedId")
	Optional<Challenge> findByIdAndChallengedIdForUpdate(@Param("id") Long id, @Param("challengedId") Long challengedId);

	/** La sfida inviata, bloccata in scrittura, per il ritiro. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Challenge c where c.id = :id and c.challenger.id = :challengerId")
	Optional<Challenge> findByIdAndChallengerIdForUpdate(@Param("id") Long id, @Param("challengerId") Long challengerId);

	/** Id delle sfide PENDING scadute ({@code expiresAt <= now}), per il job della scadenza (B3). */
	@Query("""
			select c.id from Challenge c
			where c.status = com.l9_anagrams.enums.ChallengeStatus.PENDING
			and c.expiresAt <= :now
			order by c.id
			""")
	List<Long> findDueIds(@Param("now") LocalDateTime now);

	/** Come {@link #findDueIds}, solo le sfide in cui il giocatore è sfidante o sfidato. */
	@Query("""
			select c.id from Challenge c
			where c.status = com.l9_anagrams.enums.ChallengeStatus.PENDING
			and c.expiresAt <= :now
			and (c.challenger.id = :playerId or c.challenged.id = :playerId)
			order by c.id
			""")
	List<Long> findDueIdsInvolving(@Param("playerId") Long playerId, @Param("now") LocalDateTime now);

	List<Challenge> findByStatusAndExpiresAtIsNull(ChallengeStatus status);

	boolean existsByChallengerIdAndChallengedIdAndStatus(Long challengerId, Long challengedId, ChallengeStatus status);
	boolean existsByChallengedIdAndChallengerIdAndStatus(Long challengedId, Long challengerId, ChallengeStatus status);
	List<Challenge> findByChallengedIdAndStatus(Long challengedId, ChallengeStatus status);
	List<Challenge> findByChallengerIdAndStatus(Long challengerId, ChallengeStatus status);
	List<Challenge> findByChallengedIdOrderByCreatedAtDesc(Long challengedId);
	List<Challenge> findByChallengerIdOrderByCreatedAtDesc(Long challengerId);

	/**
	 * Sfide "Da giocare": ricevute PENDING più quelle PLAYED che lo sfidato non ha ancora visto.
	 *
	 * <p>
	 * Stesso criterio del filtro {@code TO_PLAY} della lista.
	 */
	@Query("""
			select count(c) from Challenge c
			where c.challenged.id = :playerId
			and (c.status = com.l9_anagrams.enums.ChallengeStatus.PENDING
				or (c.status = com.l9_anagrams.enums.ChallengeStatus.PLAYED and c.challengedReadAt is null))
			""")
	long countToPlay(@Param("playerId") Long playerId);

	/** Id delle sfide PENDING tra due giocatori, in entrambi i versi, dalla più recente ({@code pendingChallengeId} del profilo pubblico). */
	@Query("""
			select c.id from Challenge c
			where c.status = com.l9_anagrams.enums.ChallengeStatus.PENDING
			and ((c.challenger.id = :a and c.challenged.id = :b) or (c.challenger.id = :b and c.challenged.id = :a))
			order by c.id desc
			""")
	List<Long> findPendingIdsBetween(@Param("a") Long a, @Param("b") Long b);
}
