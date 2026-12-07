package com.l9_anagrams.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.l9_anagrams.dto.notification.NotificationDto;
import com.l9_anagrams.dto.notification.NotificationEventDto;
import com.l9_anagrams.dto.notification.NotificationListDto;
import com.l9_anagrams.dto.notification.NotificationReadRequestDto;
import com.l9_anagrams.dto.notification.NotificationRefDto;
import com.l9_anagrams.entity.Notification;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.NotificationType;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.NotificationRepo;
import com.l9_anagrams.repo.PlayerRepo;

/**
 * Notifiche salvate (contratto §13): chi non è collegato le trova al rientro con {@code GET /api/notifications}.
 *
 * <p>
 * {@link #notify} salva la riga nella transazione di chi la chiama (se quella viene annullata, la notifica
 * sparisce con lei) e manda l'evento SSE NOTIFICATION_CREATED solo dopo il commit, così chi lo riceve e
 * riscarica trova già la notifica.
 */
@Service
public class NotificationService {
	public static final String EVENT_NOTIFICATION_CREATED = "NOTIFICATION_CREATED";
	static final int DEFAULT_LIMIT = 20;
	static final int MAX_LIMIT = 50;

	private final NotificationRepo notificationRepo;
	private final PlayerRepo playerRepo;
	private final NotificationSseRegistry sseRegistry;

	public NotificationService(NotificationRepo notificationRepo, PlayerRepo playerRepo,
			NotificationSseRegistry sseRegistry) {
		this.notificationRepo = notificationRepo;
		this.playerRepo = playerRepo;
		this.sseRegistry = sseRegistry;
	}

	/**
	 * Salva una notifica e, dopo il commit, la segnala sullo stream di chi la riceve.
	 *
	 * @param type  i testi li scrive il frontend
	 * @param actor chi ha causato l'evento, {@code null} per gli eventi di sistema
	 * @param ref   la sfida, partita, scambio o amicizia a cui si riferisce
	 */
	@Transactional
	public void notify(Player recipient, NotificationType type, Player actor, NotificationRefDto ref) {
		Notification notification = new Notification();
		notification.setRecipient(recipient);
		notification.setActor(actor);
		notification.setType(type);
		notification.setChallengeId(ref.challengeId());
		notification.setMatchId(ref.matchId());
		notification.setTradeId(ref.tradeId());
		notification.setFriendshipId(ref.friendshipId());
		notification.setCreatedAt(LocalDateTime.now());
		Notification saved = notificationRepo.save(notification);

		Long recipientId = recipient.getId();
		NotificationEventDto event = new NotificationEventDto(saved.getId(), type);
		afterCommit(() -> sseRegistry.send(recipientId, EVENT_NOTIFICATION_CREATED, event));
	}

	/**
	 * Notifiche dalla più recente, a pagine (§13.1).
	 *
	 * @param cursor id dell'ultima notifica della pagina precedente; {@code null} per la prima
	 * @param limit  da 1 a 50, default 20
	 * @return {@code nextCursor} è {@code null} sull'ultima pagina
	 * @throws IllegalArgumentException 400 VALIDATION_ERROR se {@code limit} o {@code cursor} non sono validi
	 */
	@Transactional(readOnly = true)
	public NotificationListDto list(String email, String cursor, Integer limit) {
		Player me = currentPlayer(email);
		int size = limit == null ? DEFAULT_LIMIT : limit;
		if (size < 1 || size > MAX_LIMIT) {
			throw new IllegalArgumentException("limit must be between 1 and " + MAX_LIMIT);
		}
		// Una in più per sapere se esiste la pagina dopo
		PageRequest page = PageRequest.of(0, size + 1);
		List<Notification> rows = cursor == null || cursor.isBlank()
				? notificationRepo.findPage(me.getId(), page)
				: notificationRepo.findPageBefore(me.getId(), parseCursor(cursor), page);

		boolean more = rows.size() > size;
		List<Notification> items = more ? rows.subList(0, size) : rows;
		String nextCursor = more ? String.valueOf(items.get(items.size() - 1).getId()) : null;
		return new NotificationListDto(items.stream().map(NotificationDto::from).toList(), nextCursor);
	}

	/**
	 * Segna come lette alcune notifiche o tutte (§13.2). Gli id di altri giocatori vengono ignorati.
	 *
	 * @throws IllegalArgumentException 400 VALIDATION_ERROR se la richiesta non ha esattamente uno tra
	 *                                  {@code ids} non vuoto e {@code all: true}
	 */
	@Transactional
	public void markRead(String email, NotificationReadRequestDto request) {
		if (request == null || request.markAll() == request.markIds()) {
			throw new IllegalArgumentException("Send either a non-empty ids list or all: true");
		}
		Player me = currentPlayer(email);
		LocalDateTime now = LocalDateTime.now();
		if (request.markAll()) {
			notificationRepo.markAllRead(me.getId(), now);
		} else {
			notificationRepo.markRead(me.getId(), request.ids(), now);
		}
	}

	/** Per il contatore della campanella in {@code GET /api/players/me} (§3.1). */
	@Transactional(readOnly = true)
	public long countUnread(Long playerId) {
		return notificationRepo.countByRecipientIdAndReadAtIsNull(playerId);
	}

	private static Long parseCursor(String cursor) {
		try {
			return Long.valueOf(cursor);
		} catch (NumberFormatException exception) {
			throw new IllegalArgumentException("Invalid cursor");
		}
	}

	private static void afterCommit(Runnable action) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			action.run();
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				action.run();
			}
		});
	}

	private Player currentPlayer(String email) {
		return playerRepo.findByAppUserEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
	}
}
