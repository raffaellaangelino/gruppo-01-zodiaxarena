package com.l9_anagrams.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.TradeStatus;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.TradeRepo;
import com.l9_anagrams.service.NotificationService;

/** GET /api/players/me (§3.1): contatori pending del solo giocatore autenticato. */
class PlayerServicePendingTest {
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final ChallengeRepo challengeRepo = mock(ChallengeRepo.class);
	private final TradeRepo tradeRepo = mock(TradeRepo.class);
	private final MatchRepo matchRepo = mock(MatchRepo.class);
	private final NotificationService notificationService = mock(NotificationService.class);
	private final PlayerServiceImpl service = new PlayerServiceImpl(playerRepo, challengeRepo, tradeRepo, matchRepo,
			notificationService);

	@Test
	void pendingCountersBelongToTheCaller() {
		stubPlayer(7L);
		stubPlayer(8L);
		when(challengeRepo.countToPlay(7L)).thenReturn(2L);
		when(tradeRepo.countByRecipientIdAndStatus(7L, TradeStatus.PENDING)).thenReturn(1L);
		when(matchRepo.countUnseenReady(7L)).thenReturn(3L);
		when(notificationService.countUnread(7L)).thenReturn(4L);
		when(matchRepo.countUnseenReady(8L)).thenReturn(1L);

		PlayerResponseDto lyra = service.getMe(7L);
		PlayerResponseDto maia = service.getMe(8L);

		assertEquals(new PlayerResponseDto.Pending(2, 1, 3), lyra.pending());
		assertEquals(4L, lyra.unreadNotifications());
		assertEquals(new PlayerResponseDto.Pending(0, 0, 1), maia.pending());
	}

	private void stubPlayer(long id) {
		AppUser user = new AppUser();
		user.setId(id);
		Player player = new Player(user, "p" + id);
		player.setId(id);
		when(playerRepo.findByAppUserId(id)).thenReturn(Optional.of(player));
	}
}
