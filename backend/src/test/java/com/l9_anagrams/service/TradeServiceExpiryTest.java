package com.l9_anagrams.service;

import static com.l9_anagrams.service.PackTestData.SIGN;
import static com.l9_anagrams.service.PackTestData.withId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import com.l9_anagrams.dto.trade.TradeCardDto;
import com.l9_anagrams.dto.trade.TradeCreateRequestDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Friendship;
import com.l9_anagrams.entity.Planet;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.entity.Trade;
import com.l9_anagrams.enums.FriendshipStatus;
import com.l9_anagrams.enums.PlanetTier;
import com.l9_anagrams.enums.TradeSide;
import com.l9_anagrams.enums.TradeStatus;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.DeckRepo;
import com.l9_anagrams.repo.FriendshipRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.TradeRepo;

import jakarta.persistence.EntityManager;

/**
 * Scambi e scadenza (B3, §9.5): expiresAt alla proposta, 409 EXPIRED alle risposte tardive,
 * nessuna carta mossa. Il passaggio a EXPIRED (ExpirationService) è simulato dal mock.
 */
class TradeServiceExpiryTest {

	private static final String EMAIL = "me@zodiax.test";
	private static final long ME = 5L;
	private static final long FRIEND = 2L;
	private static final long TRADE_ID = 10L;

	private final TradeRepo tradeRepo = mock(TradeRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final CardDefinitionRepo cardDefinitionRepo = mock(CardDefinitionRepo.class);
	private final FriendshipRepo friendshipRepo = mock(FriendshipRepo.class);
	private final PlayerCardRepo playerCardRepo = mock(PlayerCardRepo.class);
	private final DeckRepo deckRepo = mock(DeckRepo.class);
	private final ExpirationService expirationService = mock(ExpirationService.class);

	private final TradeService tradeService = new TradeService(tradeRepo, playerRepo, cardDefinitionRepo,
			friendshipRepo, new TradableCopiesCalculator(playerCardRepo, deckRepo),
			mock(NotificationSseRegistry.class), mock(NotificationService.class), mock(EntityManager.class),
			expirationService, mock(NatalDeckService.class));

	private final Player me = player(ME);
	private final Player friend = player(FRIEND);
	private final CardDefinition myCard = card(1L);
	private final CardDefinition friendCard = card(2L);
	private PlayerCard myCopy;
	private PlayerCard friendCopy;

	@BeforeEach
	void setUp() {
		when(playerRepo.findByAppUserEmail(EMAIL)).thenReturn(Optional.of(me));
		when(playerRepo.findById(FRIEND)).thenReturn(Optional.of(friend));
		myCopy = copy(100, me, myCard);
		friendCopy = copy(200, friend, friendCard);
		when(playerCardRepo.findByPlayerId(ME)).thenReturn(List.of(myCopy));
		when(playerCardRepo.findByPlayerId(FRIEND)).thenReturn(List.of(friendCopy));
		when(deckRepo.findByPlayerId(any())).thenReturn(List.of());
		when(cardDefinitionRepo.findAllById(any())).thenReturn(List.of(myCard, friendCard));
		when(friendshipRepo.findByPlayerLowIdAndPlayerHighIdAndStatus(FRIEND, ME, FriendshipStatus.ACCEPTED))
				.thenReturn(Optional.of(new Friendship()));
		when(tradeRepo.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
	}

	@Test
	void proposalExpiresSevenDaysAfterCreation() {
		tradeService.create(EMAIL, new TradeCreateRequestDto(FRIEND,
				List.of(new TradeCardDto(myCard.getId(), 1)), List.of(new TradeCardDto(friendCard.getId(), 1))));

		ArgumentCaptor<Trade> saved = ArgumentCaptor.forClass(Trade.class);
		verify(tradeRepo).save(saved.capture());
		assertEquals(saved.getValue().getCreatedAt().plusDays(7), saved.getValue().getExpiresAt());
	}

	@Test
	void acceptingAfterExpiryIs409ExpiredAndMovesNoCard() {
		Trade trade = receivedTrade();
		expiresWhenAnswered(trade);

		ApiException error = assertThrows(ApiException.class, () -> tradeService.accept(EMAIL, TRADE_ID));

		assertExpired(error);
		assertEquals(TradeStatus.EXPIRED, trade.getStatus());
		assertSame(me, myCopy.getPlayer());
		assertSame(friend, friendCopy.getPlayer());
	}

	@Test
	void acceptingJustBeforeExpiryCompletes() {
		Trade trade = receivedTrade(); // il mock di expireTrade risponde false: non ancora scaduto

		tradeService.accept(EMAIL, TRADE_ID);

		verify(expirationService).expireTrade(TRADE_ID);
		assertEquals(TradeStatus.COMPLETED, trade.getStatus());
		assertSame(me, friendCopy.getPlayer());
	}

	@Test
	void decliningAfterExpiryIs409Expired() {
		Trade trade = receivedTrade();
		expiresWhenAnswered(trade);

		assertExpired(assertThrows(ApiException.class, () -> tradeService.decline(EMAIL, TRADE_ID)));
		assertEquals(TradeStatus.EXPIRED, trade.getStatus());
	}

	@Test
	void withdrawingAfterExpiryIs409Expired() {
		Trade trade = receivedTrade();
		trade.setProposer(me);
		trade.setRecipient(friend);
		when(tradeRepo.findByIdAndProposerId(TRADE_ID, ME)).thenReturn(Optional.of(trade));
		expiresWhenAnswered(trade);

		assertExpired(assertThrows(ApiException.class, () -> tradeService.withdraw(EMAIL, TRADE_ID)));
	}

	// --- supporto -------------------------------------------------------------------

	private void expiresWhenAnswered(Trade trade) {
		when(expirationService.expireTrade(TRADE_ID)).thenAnswer(invocation -> {
			trade.setStatus(TradeStatus.EXPIRED);
			return true;
		});
	}

	private static void assertExpired(ApiException error) {
		assertEquals(HttpStatus.CONFLICT, error.getStatus());
		assertEquals(ApiErrorCode.TRADE_NO_LONGER_VALID, error.getCode());
		assertEquals(Map.of("reason", List.of("EXPIRED")), error.getDetails());
	}

	/** Proposto dall'amico: offre la sua carta e chiede la mia. */
	private Trade receivedTrade() {
		Trade trade = new Trade();
		trade.setId(TRADE_ID);
		trade.setProposer(friend);
		trade.setRecipient(me);
		trade.setStatus(TradeStatus.PENDING);
		trade.addItem(TradeSide.OFFERED, friendCard, 1);
		trade.addItem(TradeSide.REQUESTED, myCard, 1);
		when(tradeRepo.findByIdAndRecipientId(TRADE_ID, ME)).thenReturn(Optional.of(trade));
		return trade;
	}

	private static Player player(long id) {
		Player player = new Player();
		player.setId(id);
		return player;
	}

	private static CardDefinition card(long id) {
		return withId(new CardDefinition(SIGN, new Planet("Marte", PlanetTier.COMMON, 1, 1), "card.png"), id);
	}

	private static PlayerCard copy(long id, Player owner, CardDefinition card) {
		PlayerCard copy = new PlayerCard(owner, card);
		copy.setId(id);
		return copy;
	}
}
