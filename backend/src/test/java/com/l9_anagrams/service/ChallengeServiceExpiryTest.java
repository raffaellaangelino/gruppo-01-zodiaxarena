package com.l9_anagrams.service;

import static com.l9_anagrams.service.RewardTestData.player;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;

import com.l9_anagrams.entity.Challenge;
import com.l9_anagrams.entity.ChallengeDeckSnapshot;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.enums.ChallengeStatus;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.integration.engine.client.EngineClient;
import com.l9_anagrams.integration.engine.mapper.ChallengeEngineMapper;
import com.l9_anagrams.repo.ChallengeRepo;
import com.l9_anagrams.repo.CreditTransactionRepo;
import com.l9_anagrams.repo.MatchRepo;
import com.l9_anagrams.repo.PlayerRepo;

/**
 * Sfide e scadenza (B3, §7): expiresAt al lancio, 409 CHALLENGE_NOT_PENDING con motivo EXPIRED alle
 * risposte tardive, nessuna partita giocata. Il passaggio a EXPIRED (ExpirationService) è simulato dal mock.
 */
class ChallengeServiceExpiryTest {

	private static final String EMAIL = "sfidato@zodiax.test";
	private static final long CHALLENGE_ID = 10L;

	private final ChallengeRepo challengeRepo = mock(ChallengeRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final ChallengeDeckService deckService = mock(ChallengeDeckService.class);
	private final EngineClient engineClient = mock(EngineClient.class);
	private final ExpirationService expirationService = mock(ExpirationService.class);

	private final ChallengeService service = new ChallengeService(challengeRepo, mock(MatchRepo.class), playerRepo,
			deckService, engineClient, mock(ChallengeEngineMapper.class), mock(NotificationSseRegistry.class),
			mock(NotificationService.class), mock(ChallengeRewardService.class), mock(CreditTransactionRepo.class),
			expirationService);

	private final Player challenger = player(1L);
	private final Player challenged = player(2L);
	private final Challenge challenge = new Challenge();

	@BeforeEach
	void setUp() {
		challenge.setId(CHALLENGE_ID);
		challenge.setChallenger(challenger);
		challenge.setChallenged(challenged);
		challenge.setStatus(ChallengeStatus.PENDING);
		challenge.setChallengerDeckSnapshot(new ChallengeDeckSnapshot());
		when(playerRepo.findById(2L)).thenReturn(Optional.of(challenged));
		when(playerRepo.findByAppUserEmail(EMAIL)).thenReturn(Optional.of(challenged));
		when(challengeRepo.findByIdAndChallengedIdForUpdate(CHALLENGE_ID, 2L)).thenReturn(Optional.of(challenge));
		when(challengeRepo.findByIdAndChallengerIdForUpdate(CHALLENGE_ID, 2L)).thenReturn(Optional.of(challenge));
		// La sfida scade quando arriva la risposta
		when(expirationService.expireChallenge(CHALLENGE_ID)).thenAnswer(invocation -> {
			challenge.setStatus(ChallengeStatus.EXPIRED);
			return true;
		});
	}

	@Test
	void acceptingAfterExpiryIs409ExpiredAndPlaysNoMatch() {
		ApiException error = assertThrows(ApiException.class, () -> service.accept(2L, CHALLENGE_ID, 7L));

		assertExpired(error);
		assertEquals(ChallengeStatus.EXPIRED, challenge.getStatus());
		verifyNoInteractions(engineClient);
		verify(deckService, never()).snapshotOwnedDeck(any(), anyLong());
	}

	@Test
	void expiryIsCheckedBeforeTheLockedRead() {
		assertThrows(ApiException.class, () -> service.accept(2L, CHALLENGE_ID, 7L));

		InOrder order = inOrder(expirationService, challengeRepo);
		order.verify(expirationService).expireChallenge(CHALLENGE_ID);
		order.verify(challengeRepo).findByIdAndChallengedIdForUpdate(CHALLENGE_ID, 2L);
	}

	@Test
	void decliningAfterExpiryIs409Expired() {
		assertExpired(assertThrows(ApiException.class, () -> service.decline(EMAIL, CHALLENGE_ID)));
		verify(challengeRepo, never()).save(any());
	}

	@Test
	void withdrawingAfterExpiryIs409Expired() {
		assertExpired(assertThrows(ApiException.class, () -> service.withdraw(EMAIL, CHALLENGE_ID)));
	}

	@Test
	void decliningJustBeforeExpiryIsAccepted() {
		// non ancora scaduta: ExpirationService non la cambia
		doReturn(false).when(expirationService).expireChallenge(CHALLENGE_ID);

		service.decline(EMAIL, CHALLENGE_ID);

		assertEquals(ChallengeStatus.DECLINED, challenge.getStatus());
	}

	@Test
	void challengeExpiresSevenDaysAfterCreation() {
		Player opponent = player(3L);
		when(playerRepo.findById(3L)).thenReturn(Optional.of(opponent));
		when(deckService.snapshotOwnedDeck(eq(challenged), anyLong())).thenReturn(new ChallengeDeckSnapshot());

		service.create(EMAIL, 3L, 7L);

		ArgumentCaptor<Challenge> saved = ArgumentCaptor.forClass(Challenge.class);
		verify(challengeRepo).save(saved.capture());
		LocalDateTime createdAt = saved.getValue().getCreatedAt();
		assertEquals(createdAt.plusDays(7), saved.getValue().getExpiresAt());
	}

	private static void assertExpired(ApiException error) {
		assertEquals(HttpStatus.CONFLICT, error.getStatus());
		assertEquals(ApiErrorCode.CHALLENGE_NOT_PENDING, error.getCode());
		assertEquals(Map.of("reason", List.of("EXPIRED")), error.getDetails());
	}
}
