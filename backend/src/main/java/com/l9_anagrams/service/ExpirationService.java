package com.l9_anagrams.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.ChallengeEventDto;
import com.l9_anagrams.dto.notification.NotificationRefDto;
import com.l9_anagrams.dto.trade.TradeEventDto;
import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.Trade;
import com.l9_anagrams.enums.ChallengeCancelReason;
import com.l9_anagrams.enums.ChallengeStatus;
import com.l9_anagrams.enums.NotificationType;
import com.l9_anagrams.enums.TradeStatus;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.TradeRepo;

/**
 * Scadenza di sfide e scambi (B3, Q-11 e Q-12: 7 giorni dalla creazione).
 *
 * <p>
 * Ogni passaggio a EXPIRED avviene in una transazione propria (REQUIRES_NEW): resta salvato anche
 * quando chi lo chiama risponde poi con un 409 e annulla la sua transazione. La riga viene bloccata
 * (PESSIMISTIC_WRITE) e lo stato ricontrollato, quindi job e risposte tardive in parallelo producono
 * un solo passaggio e un solo evento per destinatario. Gli eventi partono dopo il commit.
 */
@Service
public class ExpirationService {
	/** Durata di sfide e scambi PENDING: un intervallo di 7 giorni, non un cambio a mezzanotte. */
	public static final Duration LIFETIME = Duration.ofDays(7);

	static final String EVENT_CHALLENGE_STATUS_CHANGED = "CHALLENGE_STATUS_CHANGED";
	static final String EVENT_TRADE_STATUS_CHANGED = "TRADE_STATUS_CHANGED";

	private final ChallengeRepo challengeRepo;
	private final TradeRepo tradeRepo;
	private final NotificationSseRegistry sseRegistry;
	private final NotificationService notificationService;
	private final Clock clock;

	@Autowired
	public ExpirationService(ChallengeRepo challengeRepo, TradeRepo tradeRepo,
			NotificationSseRegistry sseRegistry, NotificationService notificationService) {
		// Stesso orologio di createdAt (LocalDateTime.now()), non quello del calendario lunare
		this(challengeRepo, tradeRepo, sseRegistry, notificationService, Clock.systemDefaultZone());
	}

	ExpirationService(ChallengeRepo challengeRepo, TradeRepo tradeRepo,
			NotificationSseRegistry sseRegistry, NotificationService notificationService, Clock clock) {
		this.challengeRepo = challengeRepo;
		this.tradeRepo = tradeRepo;
		this.sseRegistry = sseRegistry;
		this.notificationService = notificationService;
		this.clock = clock;
	}

	/** {@code expiresAt} di una sfida o di uno scambio creato in {@code createdAt}. */
	public static LocalDateTime expiresAt(LocalDateTime createdAt) {
		return createdAt.plus(LIFETIME);
	}

	/** Scaduto alla scadenza esatta o dopo; senza {@code expiresAt} non scade. */
	static boolean isDue(LocalDateTime expiresAt, LocalDateTime now) {
		return expiresAt != null && !now.isBefore(expiresAt);
	}

	// ------------------------------------------------------------------ singola risorsa

	/**
	 * Porta la sfida a EXPIRED se è PENDING e scaduta, e avvisa i due giocatori.
	 *
	 * @return {@code true} se l'ha cambiata adesso; {@code false} anche se la sfida non esiste
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public boolean expireChallenge(Long challengeId) {
		LocalDateTime now = now();
		return challengeRepo.findByIdForUpdate(challengeId)
				.map(challenge -> expire(challenge, now))
				.orElse(false);
	}

	/**
	 * Porta lo scambio a EXPIRED se è PENDING e scaduto. Nessuna carta si muove.
	 *
	 * @return {@code true} se l'ha cambiato adesso; {@code false} anche se lo scambio non esiste
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public boolean expireTrade(Long tradeId) {
		LocalDateTime now = now();
		return tradeRepo.findByIdForUpdate(tradeId)
				.map(trade -> expire(trade, now))
				.orElse(false);
	}

	/** Prima di elenchi e contatori: scadono le sfide e gli scambi del giocatore già oltre la scadenza. */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void expireDueFor(Long playerId) {
		LocalDateTime now = now();
		for (Long id : challengeRepo.findDueIdsInvolving(playerId, now)) {
			challengeRepo.findByIdForUpdate(id).ifPresent(challenge -> expire(challenge, now));
		}
		for (Long id : tradeRepo.findDueIdsInvolving(playerId, now)) {
			tradeRepo.findByIdForUpdate(id).ifPresent(trade -> expire(trade, now));
		}
	}

	// ------------------------------------------------------------------ per il job

	/** Sfide PENDING già oltre la scadenza, senza bloccarle: il job le blocca una alla volta. */
	public List<Long> dueChallengeIds() {
		return challengeRepo.findDueIds(now());
	}

	/** Scambi PENDING già oltre la scadenza, senza bloccarli. */
	public List<Long> dueTradeIds() {
		return tradeRepo.findDueIds(now());
	}

	/**
	 * Completa le sfide e gli scambi PENDING creati prima delle scadenze ({@code expiresAt} null).
	 *
	 * <p>
	 * Ricevono {@code createdAt} + 7 giorni. Quelli più vecchi di una settimana scadono al passaggio
	 * successivo del job.
	 *
	 * @return quante righe sono state completate
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public int backfillMissingExpiry() {
		int updated = 0;
		for (Challenge challenge : challengeRepo.findByStatusAndExpiresAtIsNull(ChallengeStatus.PENDING)) {
			challenge.setExpiresAt(expiresAt(challenge.getCreatedAt()));
			updated++;
		}
		for (Trade trade : tradeRepo.findByStatusAndExpiresAtIsNull(TradeStatus.PENDING)) {
			trade.setExpiresAt(expiresAt(trade.getCreatedAt()));
			updated++;
		}
		return updated;
	}

	// ------------------------------------------------------------------ passaggio a EXPIRED

	/** Ricontrolla lo stato sulla riga bloccata: lo stesso passaggio non produce due eventi. */
	private boolean expire(Challenge challenge, LocalDateTime now) {
		if (challenge.getStatus() != ChallengeStatus.PENDING || !isDue(challenge.getExpiresAt(), now)) {
			return false;
		}
		challenge.setStatus(ChallengeStatus.EXPIRED);
		challenge.setCancelReason(ChallengeCancelReason.EXPIRED);
		challenge.setUpdatedAt(now);
		challengeRepo.save(challenge);

		Long challengeId = challenge.getId();
		Long challengerId = challenge.getChallenger().getId();
		Long challengedId = challenge.getChallenged().getId();
		ChallengeEventDto event = new ChallengeEventDto(challengeId, null, ChallengeStatus.EXPIRED.name());
		sseRegistry.sendAfterCommit(challengerId, EVENT_CHALLENGE_STATUS_CHANGED, event);
		sseRegistry.sendAfterCommit(challengedId, EVENT_CHALLENGE_STATUS_CHANGED, event);
		NotificationRefDto ref = NotificationRefDto.challenge(challengeId);
		notificationService.notify(challenge.getChallenger(), NotificationType.CHALLENGE_EXPIRED, challenge.getChallenged(), ref);
		notificationService.notify(challenge.getChallenged(), NotificationType.CHALLENGE_EXPIRED, challenge.getChallenger(), ref);
		return true;
	}

	/** Solo SSE: il contratto (§13.1) non prevede una notifica salvata per gli scambi scaduti. */
	private boolean expire(Trade trade, LocalDateTime now) {
		if (trade.getStatus() != TradeStatus.PENDING || !isDue(trade.getExpiresAt(), now)) {
			return false;
		}
		trade.setStatus(TradeStatus.EXPIRED);
		trade.setRespondedAt(now);
		tradeRepo.save(trade);

		Long proposerId = trade.getProposer().getId();
		Long recipientId = trade.getRecipient().getId();
		TradeEventDto event = new TradeEventDto(trade.getId(), TradeStatus.EXPIRED.name());
		sseRegistry.sendAfterCommit(proposerId, EVENT_TRADE_STATUS_CHANGED, event);
		sseRegistry.sendAfterCommit(recipientId, EVENT_TRADE_STATUS_CHANGED, event);
		return true;
	}

	private LocalDateTime now() {
		return LocalDateTime.now(clock);
	}
}
