package com.l9_anagrams.service;

import static com.l9_anagrams.service.PackTestData.SIGN;
import static com.l9_anagrams.service.PackTestData.withId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
 * Scambi solo tra amici (Contratto API §9.2, §9.3, §9.5, §19; task B4).
 *
 * ME ha l'id più alto di FRIEND, così si verifica anche che la riga Friendship
 * venga cercata con l'id più basso in playerLow.
 */
class TradeServiceFriendshipTest {

	private static final String EMAIL = "me@zodiax.test";
	private static final long ME = 5L;
	private static final long FRIEND = 2L;

	private final TradeRepo tradeRepo = mock(TradeRepo.class);
	private final PlayerRepo playerRepo = mock(PlayerRepo.class);
	private final CardDefinitionRepo cardDefinitionRepo = mock(CardDefinitionRepo.class);
	private final FriendshipRepo friendshipRepo = mock(FriendshipRepo.class);
	private final PlayerCardRepo playerCardRepo = mock(PlayerCardRepo.class);
	private final DeckRepo deckRepo = mock(DeckRepo.class);

	private final TradeService tradeService = new TradeService(tradeRepo, playerRepo, cardDefinitionRepo,
			friendshipRepo, new TradableCopiesCalculator(playerCardRepo, deckRepo),
			mock(NotificationSseRegistry.class), mock(NotificationService.class), mock(EntityManager.class),
			mock(ExpirationService.class), mock(NatalDeckService.class));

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
		when(tradeRepo.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
	}

	// --- proposta (§9.3) ------------------------------------------------------------

	@Test
	void proposingToAStrangerIsForbidden() {
		ApiException error = assertThrows(ApiException.class, () -> tradeService.create(EMAIL, proposal()));

		assertNotFriends(error);
		verify(tradeRepo, never()).save(any());
	}

	@Test
	void pendingFriendRequestIsNotEnough() {
		when(friendshipRepo.findByPlayerLowIdAndPlayerHighIdAndStatus(FRIEND, ME, FriendshipStatus.PENDING))
				.thenReturn(Optional.of(new Friendship()));

		ApiException error = assertThrows(ApiException.class, () -> tradeService.create(EMAIL, proposal()));

		assertNotFriends(error);
		verify(tradeRepo, never()).save(any());
	}

	@Test
	void proposingToAFriendCreatesThePendingTrade() {
		makeFriends();

		tradeService.create(EMAIL, proposal());

		verify(tradeRepo).save(any(Trade.class));
	}

	// --- tavolo dello scambio (§9.2) ------------------------------------------------

	@Test
	void tradableCardsOfAStrangerAreForbidden() {
		ApiException error = assertThrows(ApiException.class, () -> tradeService.tradableCards(EMAIL, FRIEND));

		assertNotFriends(error);
	}

	@Test
	void tradableCardsOfAFriendAreListed() {
		makeFriends();

		assertEquals(1, tradeService.tradableCards(EMAIL, FRIEND).size());
	}

	// --- accettazione (§9.5) --------------------------------------------------------

	@Test
	void acceptingAfterTheFriendshipWasRemovedMovesNoCard() {
		Trade trade = receivedTrade();

		ApiException error = assertThrows(ApiException.class, () -> tradeService.accept(EMAIL, 10L));

		assertEquals(HttpStatus.CONFLICT, error.getStatus());
		assertEquals(ApiErrorCode.TRADE_NO_LONGER_VALID, error.getCode());
		assertEquals(Map.of("reason", List.of("NO_LONGER_FRIENDS")), error.getDetails());
		assertEquals(TradeStatus.PENDING, trade.getStatus());
		assertNull(trade.getRespondedAt());
		assertSame(me, myCopy.getPlayer());
		assertSame(friend, friendCopy.getPlayer());
		verify(tradeRepo, never()).save(any());
	}

	@Test
	void acceptingBetweenFriendsMovesTheCards() {
		makeFriends();
		Trade trade = receivedTrade();

		tradeService.accept(EMAIL, 10L);

		assertEquals(TradeStatus.COMPLETED, trade.getStatus());
		assertSame(me, friendCopy.getPlayer());
		assertSame(friend, myCopy.getPlayer());
	}

	// --- supporto -------------------------------------------------------------------

	/** Amicizia accettata, cercata solo con low = FRIEND (2) e high = ME (5). */
	private void makeFriends() {
		when(friendshipRepo.findByPlayerLowIdAndPlayerHighIdAndStatus(FRIEND, ME, FriendshipStatus.ACCEPTED))
				.thenReturn(Optional.of(new Friendship()));
	}

	/** Io do la mia carta e ricevo quella dell'amico. */
	private TradeCreateRequestDto proposal() {
		return new TradeCreateRequestDto(FRIEND,
				List.of(new TradeCardDto(myCard.getId(), 1)),
				List.of(new TradeCardDto(friendCard.getId(), 1)));
	}

	/** Proposto dall'amico: offre la sua carta e chiede la mia. */
	private Trade receivedTrade() {
		Trade trade = new Trade();
		trade.setId(10L);
		trade.setProposer(friend);
		trade.setRecipient(me);
		trade.setStatus(TradeStatus.PENDING);
		trade.addItem(TradeSide.OFFERED, friendCard, 1);
		trade.addItem(TradeSide.REQUESTED, myCard, 1);
		when(tradeRepo.findByIdAndRecipientId(10L, ME)).thenReturn(Optional.of(trade));
		return trade;
	}

	private static void assertNotFriends(ApiException error) {
		assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
		assertEquals(ApiErrorCode.NOT_FRIENDS, error.getCode());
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
