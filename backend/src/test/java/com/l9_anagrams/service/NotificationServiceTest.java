package com.l9_anagrams.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.l9_anagrams.dto.notification.NotificationEventDto;
import com.l9_anagrams.dto.notification.NotificationListDto;
import com.l9_anagrams.dto.notification.NotificationReadRequestDto;
import com.l9_anagrams.dto.notification.NotificationRefDto;
import com.l9_anagrams.entity.Notification;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.NotificationType;
import com.l9_anagrams.repo.NotificationRepo;
import com.l9_anagrams.repo.PlayerRepo;

/** Notifiche salvate (contratto §13). */
class NotificationServiceTest {
	private static final String EMAIL = "lyra@example.com";

	private final NotificationRepo notificationRepo = mock(NotificationRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final NotificationSseRegistry sseRegistry = mock(NotificationSseRegistry.class);
	private final NotificationService service = new NotificationService(notificationRepo, playerRepo, sseRegistry);

	private final Player me = player(1L, "Lyra");
	private final Player other = player(2L, "Maia");

	@BeforeEach
	void setUp() {
		when(playerRepo.findByAppUserEmail(EMAIL)).thenReturn(Optional.of(me));
		when(notificationRepo.save(any())).thenAnswer(invocation -> {
			Notification saved = invocation.getArgument(0);
			saved.setId(301L);
			return saved;
		});
	}

	@AfterEach
	void tearDown() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	void notifySavesTheRowEvenWithoutOpenStreams() {
		service.notify(me, NotificationType.CHALLENGE_RECEIVED, other, NotificationRefDto.challenge(31L));

		ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
		verify(notificationRepo).save(captor.capture());
		Notification saved = captor.getValue();
		assertEquals(me, saved.getRecipient());
		assertEquals(other, saved.getActor());
		assertEquals(NotificationType.CHALLENGE_RECEIVED, saved.getType());
		assertEquals(31L, saved.getChallengeId());
		assertNull(saved.getTradeId());
		assertNull(saved.getReadAt());
		// Senza transazione l'evento parte subito
		verify(sseRegistry).send(1L, NotificationService.EVENT_NOTIFICATION_CREATED,
				new NotificationEventDto(301L, NotificationType.CHALLENGE_RECEIVED));
	}

	@Test
	void notifySendsTheEventOnlyAfterCommit() {
		TransactionSynchronizationManager.initSynchronization();

		service.notify(me, NotificationType.TRADE_RECEIVED, other, NotificationRefDto.trade(8L));

		verify(sseRegistry, never()).send(anyLong(), anyString(), any());
		List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
		assertEquals(1, synchronizations.size());
		synchronizations.get(0).afterCommit();
		verify(sseRegistry).send(1L, NotificationService.EVENT_NOTIFICATION_CREATED,
				new NotificationEventDto(301L, NotificationType.TRADE_RECEIVED));
	}

	@Test
	void listReturnsNextCursorWhenThereIsAnotherPage() {
		// limit 2: il repository ne restituisce 3 (una in più) → c'è una pagina dopo
		when(notificationRepo.findPage(eq(1L), any(Pageable.class))).thenReturn(rows(30, 29, 28));

		NotificationListDto page = service.list(EMAIL, null, 2);

		assertEquals(List.of(30L, 29L), page.items().stream().map(item -> item.id()).toList());
		assertEquals("29", page.nextCursor());
	}

	@Test
	void listUsesTheCursorAndEndsWithNull() {
		when(notificationRepo.findPageBefore(eq(1L), eq(29L), any(Pageable.class))).thenReturn(rows(28));

		NotificationListDto page = service.list(EMAIL, "29", 2);

		assertEquals(1, page.items().size());
		assertNull(page.nextCursor());
		assertFalse(page.items().get(0).read());
	}

	@Test
	void listRejectsInvalidCursorAndLimit() {
		assertThrows(IllegalArgumentException.class, () -> service.list(EMAIL, "abc", null));
		assertThrows(IllegalArgumentException.class, () -> service.list(EMAIL, null, 0));
		assertThrows(IllegalArgumentException.class, () -> service.list(EMAIL, null, 51));
	}

	@Test
	void markReadByIdsOnlyTouchesMyNotifications() {
		service.markRead(EMAIL, new NotificationReadRequestDto(List.of(301L, 302L), null));

		verify(notificationRepo).markRead(eq(1L), eq(List.of(301L, 302L)), any(LocalDateTime.class));
		verify(notificationRepo, never()).markAllRead(anyLong(), any());
	}

	@Test
	void markReadAll() {
		service.markRead(EMAIL, new NotificationReadRequestDto(null, true));

		verify(notificationRepo).markAllRead(eq(1L), any(LocalDateTime.class));
	}

	@Test
	void markReadNeedsExactlyOneOfIdsAndAll() {
		assertThrows(IllegalArgumentException.class,
				() -> service.markRead(EMAIL, new NotificationReadRequestDto(null, null)));
		assertThrows(IllegalArgumentException.class,
				() -> service.markRead(EMAIL, new NotificationReadRequestDto(List.of(), false)));
		assertThrows(IllegalArgumentException.class,
				() -> service.markRead(EMAIL, new NotificationReadRequestDto(List.of(301L), true)));
	}

	@Test
	void readFlagFollowsReadAt() {
		Notification read = rows(5).get(0);
		read.setReadAt(LocalDateTime.now());
		when(notificationRepo.findPage(eq(1L), any(Pageable.class))).thenReturn(List.of(read));

		assertTrue(service.list(EMAIL, null, null).items().get(0).read());
	}

	private List<Notification> rows(long... ids) {
		return LongStream.of(ids).mapToObj(id -> {
			Notification notification = new Notification();
			notification.setId(id);
			notification.setRecipient(me);
			notification.setActor(other);
			notification.setType(NotificationType.CHALLENGE_RECEIVED);
			notification.setChallengeId(id);
			notification.setCreatedAt(LocalDateTime.now());
			return notification;
		}).toList();
	}

	private static Player player(long id, String nickname) {
		Player player = new Player();
		player.setId(id);
		player.setNickName(nickname);
		return player;
	}
}
