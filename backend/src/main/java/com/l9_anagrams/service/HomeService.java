package com.l9_anagrams.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.l9_anagrams.dto.ChallengeItemDto;
import com.l9_anagrams.dto.deck.DeckResponse;
import com.l9_anagrams.dto.home.CardThumbDto;
import com.l9_anagrams.dto.home.FullMoonDto;
import com.l9_anagrams.dto.home.HomeDeckDto;
import com.l9_anagrams.dto.home.HomePacksDto;
import com.l9_anagrams.dto.home.HomeResponseDto;
import com.l9_anagrams.dto.home.WaitingItemDto;
import com.l9_anagrams.dto.shop.ShopPacksResponseDto;
import com.l9_anagrams.dto.shop.ShopPacksResponseDto.PackDto;
import com.l9_anagrams.dto.trade.TradeCardDto;
import com.l9_anagrams.dto.trade.TradeItemDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.DeckSlot;
import com.l9_anagrams.enums.ChallengeStatus;
import com.l9_anagrams.enums.TradeStatus;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.DeckRepo;

import lombok.RequiredArgsConstructor;

/**
 * Home del giocatore, {@code GET /api/home} (contratto §3.2).
 *
 * <p>
 * Si compone dai servizi che esistono già (sfide, scambi, mazzi, negozio), con gli stessi filtri
 * che usava il frontend. Volutamente senza @Transactional: ogni servizio apre la sua transazione. Così un errore
 * dell'engine in getDeck non segna rollback-only una transazione comune e non fa fallire
 * tutta la Home.
 */
@Service
@RequiredArgsConstructor
public class HomeService {

	private static final Logger log = LoggerFactory.getLogger(HomeService.class);

	private final ChallengeService challengeService;
	private final TradeService tradeService;
	private final DeckService deckService;
	private final ShopService shopService;
	private final DeckRepo deckRepo;
	private final CardDefinitionRepo cardDefinitionRepo;
	private final MissionService missionService;
	private final LunarCalendar lunarCalendar;

	/**
	 * Compone la Home. Se l'engine non risponde, la Home arriva lo stesso senza il Cielo.
	 *
	 * @param includeDeck se effettuare la lettura e la validazione del mazzo
	 * @param playerId da {@code AppUserPrincipal.userId()}; {@code email} identifica lo stesso giocatore
	 */
	public HomeResponseDto getHome(String email, Long playerId, boolean includeDeck) {
		return new HomeResponseDto(
				missionService.rewardedChallengesToday(playerId),
				waiting(email),
				includeDeck ? deck(email, playerId) : null,
				missionService.dailyMissionsToday(playerId),
				packs(playerId),
				fullMoon());
	}

	/** Prossima luna piena (inizio del prossimo ciclo) e finestra di cambio Fazione del ciclo in corso. */
	private FullMoonDto fullMoon() {
		Instant now = lunarCalendar.now();
		LunarCycle cycle = lunarCalendar.cycleAt(now);
		return new FullMoonDto(cycle.end(), cycle.isFactionWindowOpen(now));
	}

	// ------------------------------------------------------------ Ti aspettano

	private List<WaitingItemDto> waiting(String email) {
		List<ChallengeItemDto> toPlay = challengeService.list(email, "TO_PLAY").items();
		List<WaitingItemDto> waiting = new ArrayList<>();
		toPlay.stream()
				.filter(c -> c.status() == ChallengeStatus.PENDING)
				.map(c -> WaitingItemDto.challengeReceived(c.id(), c.opponent(), c.createdAt()))
				.forEach(waiting::add);
		toPlay.stream()
				.filter(c -> c.status() == ChallengeStatus.PLAYED && c.matchId() != null)
				.map(c -> WaitingItemDto.replayUnseen(c.matchId(), c.opponent()))
				.forEach(waiting::add);
		tradeService.list(email, "RECEIVED").items().stream()
				.filter(t -> t.status() == TradeStatus.PENDING)
				.map(this::tradeReceived)
				.forEach(waiting::add);
		return waiting;
	}

	/** {@code give} e {@code receive} sono dal punto di vista di chi guarda: "ricevi" sono le carte offerte. */
	private WaitingItemDto tradeReceived(TradeItemDto trade) {
		return WaitingItemDto.tradeReceived(trade.id(), trade.counterpart(),
				quantity(trade.receive()), quantity(trade.give()), trade.expiresAt());
	}

	private static int quantity(List<TradeCardDto> cards) {
		return cards == null ? 0 : cards.stream().mapToInt(TradeCardDto::quantity).sum();
	}

	// -------------------------------------------------------------------- Cielo

	/**
	 * Il mazzo modificato più di recente, il primo di {@code GET /decks}.
	 *
	 * @return {@code null} se il giocatore non ha mazzi o l'engine non risponde
	 */
	private HomeDeckDto deck(String email, Long playerId) {
		Deck latest = deckRepo.findByPlayerId(playerId).stream()
				.max(Comparator.comparing(Deck::getUpdatedAt, Comparator.nullsFirst(Comparator.naturalOrder())))
				.orElse(null);
		if (latest == null) {
			return null;
		}
		DeckResponse deck;
		try {
			deck = deckService.getDeck(email, latest.getId());
		} catch (ApiException e) {
			// Senza engine non sappiamo se il mazzo è valido: la Home si mostra lo stesso, senza Cielo
			log.warn("Home: deck {} not available ({})", latest.getId(), e.getMessage());
			return null;
		}
		return new HomeDeckDto(deck.name(), deck.valid(), cards(deck.slots()));
	}

	/** Le creature negli slot dei pianeti, nell'ordine del regolamento; gli slot vuoti si saltano. */
	private List<CardThumbDto> cards(Map<DeckSlot, Long> slots) {
		List<Long> ids = DeckSlot.PLANET_SLOTS.stream()
				.map(slots::get)
				.filter(Objects::nonNull)
				.toList();
		if (ids.isEmpty()) {
			return List.of();
		}
		Map<Long, CardDefinition> byId = cardDefinitionRepo.findAllById(ids).stream()
				.collect(Collectors.toMap(CardDefinition::getId, Function.identity()));
		return ids.stream()
				.map(byId::get)
				.filter(Objects::nonNull)
				.map(CardThumbDto::from)
				.toList();
	}

	// --------------------------------------------------------------- Pacchetti

	/**
	 * Quanti pacchetti si possono comprare: saldo diviso il prezzo del più economico.
	 *
	 * @return {@code null} se il negozio non ha pacchetti a pagamento
	 */
	private HomePacksDto packs(Long playerId) {
		ShopPacksResponseDto shop = shopService.listPacks(playerId);
		int cheapest = shop.packs().stream()
				.mapToInt(PackDto::price)
				.min()
				.orElse(0);
		if (cheapest <= 0) {
			return null;
		}
		return new HomePacksDto(shop.balance() / cheapest, shop.sunCounter());
	}
}
