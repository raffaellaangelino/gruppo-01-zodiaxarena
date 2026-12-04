package com.l9_anagrams.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.l9_anagrams.entity.Trade;
import com.l9_anagrams.enums.TradeStatus;

public interface TradeRepo extends JpaRepository<Trade, Long> {

	/** Box RECEIVED (recipient) e SENT (proposer): scambi in uno stato, dal più recente. */
	List<Trade> findByRecipientIdAndStatusOrderByCreatedAtDesc(Long recipientId, TradeStatus status);

	/** pending.trades (§3.1): scambi ricevuti in uno stato (PENDING, come la lista RECEIVED). */
	long countByRecipientIdAndStatus(Long recipientId, TradeStatus status);

	List<Trade> findByProposerIdAndStatusOrderByCreatedAtDesc(Long proposerId, TradeStatus status);

	/** Box CLOSED: tutti gli stati diversi da PENDING, in entrambe le direzioni. */
	@Query("""
			select t from Trade t
			where (t.proposer.id = :playerId or t.recipient.id = :playerId)
			and t.status <> com.l9_anagrams.enums.TradeStatus.PENDING
			order by t.createdAt desc
			""")
	List<Trade> findClosed(@Param("playerId") Long playerId);

	/** Lo scambio, solo se chi guarda è proposer o recipient (altrimenti 404). */
	@Query("select t from Trade t where t.id = :id and (t.proposer.id = :playerId or t.recipient.id = :playerId)")
	Optional<Trade> findByIdAndParticipant(@Param("id") Long id, @Param("playerId") Long playerId);

	/** Lo scambio, solo se chi guarda è il recipient (accept, decline). */
	Optional<Trade> findByIdAndRecipientId(Long id, Long recipientId);

	/** Lo scambio, solo se chi guarda è il proposer (withdraw). */
	Optional<Trade> findByIdAndProposerId(Long id, Long proposerId);

	/** Scambi PENDING in cui il giocatore è proposer o recipient (invalidazione dopo un riciclo, D-023). */
	@Query("""
			select t from Trade t
			where t.status = com.l9_anagrams.enums.TradeStatus.PENDING
			and (t.proposer.id = :playerId or t.recipient.id = :playerId)
			order by t.id
			""")
	List<Trade> findPendingInvolving(@Param("playerId") Long playerId);

	/** Carte del catalogo che il giocatore offre in scambi PENDING (campo inOpenTrade della collezione). */
	@Query("""
			select distinct i.cardDefinition.id from TradeItem i
			where i.trade.proposer.id = :playerId
			and i.trade.status = com.l9_anagrams.enums.TradeStatus.PENDING
			and i.side = com.l9_anagrams.enums.TradeSide.OFFERED
			""")
	List<Long> findCardIdsOfferedInPendingTrades(@Param("playerId") Long playerId);
}
