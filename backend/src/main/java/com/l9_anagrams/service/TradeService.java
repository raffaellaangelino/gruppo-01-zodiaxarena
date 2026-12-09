package com.l9_anagrams.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.PlayerReferenceDto;
import com.l9_anagrams.dto.notification.NotificationRefDto;
import com.l9_anagrams.dto.trade.TradableCardDto;
import com.l9_anagrams.dto.trade.TradeAcceptResponseDto;
import com.l9_anagrams.dto.trade.TradeCardDto;
import com.l9_anagrams.dto.trade.TradeCreateRequestDto;
import com.l9_anagrams.dto.trade.TradeDetailDto;
import com.l9_anagrams.dto.trade.TradeEventDto;
import com.l9_anagrams.dto.trade.TradeItemDto;
import com.l9_anagrams.dto.trade.TradeListResponseDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.entity.Trade;
import com.l9_anagrams.entity.TradeItem;
import com.l9_anagrams.enums.FriendshipStatus;
import com.l9_anagrams.enums.NotificationType;
import com.l9_anagrams.enums.TradeInvalidReason;
import com.l9_anagrams.enums.TradeSide;
import com.l9_anagrams.enums.TradeStatus;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.FriendshipRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.repo.TradeRepo;
import com.l9_anagrams.service.TradableCopiesCalculator.Inventory;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

/**
 * Scambi tra giocatori amici (contratto §9), sul modello delle Sfide.
 *
 * <p>
 * Nelle API si parla solo di carte del catalogo {@code { cardId, quantity }}; quali copie ({@code PlayerCard})
 * passano di mano lo decide questo service, all'accettazione. Le copie offerte in scambi
 * PENDING non sono bloccate: vince il primo scambio accettato.
 */
@Service
public class TradeService {
	static final int MIN_CARDS_PER_SIDE = 1;
	static final int MAX_CARDS_PER_SIDE = 5;

	private static final String EVENT_TRADE_RECEIVED = "TRADE_RECEIVED";
	private static final String EVENT_TRADE_STATUS_CHANGED = "TRADE_STATUS_CHANGED";

	private final TradeRepo tradeRepo;
	private final PlayerRepo playerRepo;
	private final CardDefinitionRepo cardDefinitionRepo;
	private final FriendshipRepo friendshipRepo;
	private final TradableCopiesCalculator tradableCopies;
	private final NotificationSseRegistry sseRegistry;
	private final NotificationService notificationService;
	private final EntityManager entityManager;
	private final ExpirationService expirationService;
	private final NatalDeckService natalDeckService;

	public TradeService(
			TradeRepo tradeRepo,
			PlayerRepo playerRepo,
			CardDefinitionRepo cardDefinitionRepo,
			FriendshipRepo friendshipRepo,
			TradableCopiesCalculator tradableCopies,
			NotificationSseRegistry sseRegistry,
			NotificationService notificationService,
			EntityManager entityManager,
			ExpirationService expirationService,
			NatalDeckService natalDeckService) {
		this.tradeRepo = tradeRepo;
		this.playerRepo = playerRepo;
		this.cardDefinitionRepo = cardDefinitionRepo;
		this.friendshipRepo = friendshipRepo;
		this.tradableCopies = tradableCopies;
		this.sseRegistry = sseRegistry;
		this.notificationService = notificationService;
		this.entityManager = entityManager;
		this.expirationService = expirationService;
		this.natalDeckService = natalDeckService;
	}

	// ------------------------------------------------------------------ elenchi

	/**
	 * Scambi di una casella (§9.1).
	 *
	 * @param box {@code RECEIVED} e {@code SENT}: gli scambi PENDING; {@code CLOSED}: tutti gli altri
	 * @throws IllegalArgumentException 400 VALIDATION_ERROR se la casella non è una delle tre
	 */
	@Transactional(readOnly = true)
	public TradeListResponseDto list(String email, String box) {
		Player me = currentPlayer(email);
		List<Trade> trades;
		if ("RECEIVED".equalsIgnoreCase(box)) {
			trades = tradeRepo.findByRecipientIdAndStatusOrderByCreatedAtDesc(me.getId(), TradeStatus.PENDING);
		} else if ("SENT".equalsIgnoreCase(box)) {
			trades = tradeRepo.findByProposerIdAndStatusOrderByCreatedAtDesc(me.getId(), TradeStatus.PENDING);
		} else if ("CLOSED".equalsIgnoreCase(box)) {
			trades = tradeRepo.findClosed(me.getId());
		} else {
			throw new IllegalArgumentException("box must be RECEIVED, SENT or CLOSED");
		}
		return new TradeListResponseDto(trades.stream().map(trade -> toItem(trade, me)).toList());
	}

	/**
	 * Le carte che un amico può dare (§9.2), con il segno "TI MANCA" per quelle che chi guarda non ha.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore non esiste
	 * @throws ApiException              403 NOT_FRIENDS se i due non sono amici
	 */
	@Transactional(readOnly = true)
	public List<TradableCardDto> tradableCards(String email, Long playerId) {
		Player me = currentPlayer(email);
		Player other = playerRepo.findById(playerId)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato"));
		requireFriends(me, other);

		Inventory theirs = tradableCopies.inventoryOf(other);
		Inventory mine = tradableCopies.inventoryOf(me);
		return theirs.ownedCardIds().stream()
				.sorted()
				.filter(cardId -> theirs.tradableCopies(cardId) > 0)
				.map(cardId -> new TradableCardDto(cardId, theirs.tradableCopies(cardId), mine.quantity(cardId) == 0))
				.toList();
	}

	/**
	 * Lo scambio con le conseguenze per chi guarda (§9.4): carte che gli mancano e carte che finirebbe.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se lo scambio non esiste o il giocatore non ne fa parte
	 */
	@Transactional(readOnly = true)
	public TradeDetailDto get(String email, Long tradeId) {
		Player me = currentPlayer(email);
		Trade trade = tradeRepo.findByIdAndParticipant(tradeId, me.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Scambio non trovato"));
		return toDetail(trade, me, tradableCopies.inventoryOf(me));
	}

	// ----------------------------------------------------------------- proposta

	/**
	 * Propone uno scambio (§9.3). Nessun limite al numero di scambi PENDING.
	 *
	 * <p>
	 * I controlli seguono l'ordine dei {@code @throws}.
	 *
	 * @throws IllegalArgumentException  400 VALIDATION_ERROR se una carta è ripetuta nello stesso lato
	 *                                   o ha quantità minore di 1
	 * @throws ConflictException         409 CANNOT_TRADE_SELF se il destinatario è il giocatore stesso
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il destinatario non esiste
	 * @throws ApiException              403 NOT_FRIENDS se i due non sono amici
	 * @throws ApiException              422 TRADE_SIZE se un lato non ha da 1 a 5 carte
	 * @throws ApiException              422 CARD_NOT_TRADABLE se una carta offerta è in un mazzo o è il Sole iniziale
	 * @throws ApiException              422 NOT_ENOUGH_COPIES se uno dei due non ha abbastanza copie scambiabili
	 */
	@Transactional
	public TradeDetailDto create(String email, TradeCreateRequestDto request) {
		requireWellFormed(request.give(), "give");
		requireWellFormed(request.receive(), "receive");

		Player me = currentPlayer(email);
		if (me.getId().equals(request.recipientId())) {
			throw new ConflictException(ApiErrorCode.CANNOT_TRADE_SELF, "A player cannot trade with themselves");
		}
		Player recipient = playerRepo.findById(request.recipientId())
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato"));
		requireFriends(me, recipient);

		requireSize(request.give(), "give");
		requireSize(request.receive(), "receive");

		Inventory mine = tradableCopies.inventoryOf(me);
		Inventory theirs = tradableCopies.inventoryOf(recipient);
		for (TradeCardDto card : request.give()) {
			if (mine.quantity(card.cardId()) > 0 && mine.tradableCopies(card.cardId()) == 0) {
				throw unprocessable(ApiErrorCode.CARD_NOT_TRADABLE,
						"Card " + card.cardId() + " is in a deck or is your starter Sun");
			}
		}
		for (TradeCardDto card : request.give()) {
			if (card.quantity() > mine.tradableCopies(card.cardId())) {
				throw unprocessable(ApiErrorCode.NOT_ENOUGH_COPIES,
						"Not enough tradable copies of card " + card.cardId() + " to give");
			}
		}
		for (TradeCardDto card : request.receive()) {
			if (card.quantity() > theirs.tradableCopies(card.cardId())) {
				throw unprocessable(ApiErrorCode.NOT_ENOUGH_COPIES,
						"The other player has not enough tradable copies of card " + card.cardId());
			}
		}

		Trade trade = new Trade();
		trade.setProposer(me);
		trade.setRecipient(recipient);
		trade.setStatus(TradeStatus.PENDING);
		trade.setCreatedAt(LocalDateTime.now());
		trade.setExpiresAt(ExpirationService.expiresAt(trade.getCreatedAt()));
		Map<Long, CardDefinition> cards = cardsById(request.give(), request.receive());
		request.give().forEach(card -> trade.addItem(TradeSide.OFFERED, cards.get(card.cardId()), card.quantity()));
		request.receive().forEach(card -> trade.addItem(TradeSide.REQUESTED, cards.get(card.cardId()), card.quantity()));
		tradeRepo.save(trade);

		sseRegistry.sendAfterCommit(recipient.getId(), EVENT_TRADE_RECEIVED,
				new TradeEventDto(trade.getId(), TradeStatus.PENDING.name()));
		notificationService.notify(recipient, NotificationType.TRADE_RECEIVED, me, NotificationRefDto.trade(trade.getId()));
		return toDetail(trade, me, mine);
	}

	// ---------------------------------------------------------------- risposte

	/**
	 * Accetta uno scambio ricevuto (§9.5): o si muovono tutte le carte o nessuna.
	 *
	 * <p>
	 * Le copie ricontrollate ora devono coprire ancora entrambi i lati. {@code noRollbackFor}: quando
	 * le carte non ci sono più, lo stato INVALID va salvato anche se la risposta è un 409.
	 * Le carte ricevute risultano nuove e possono completare il mazzo natale.
	 *
	 * @return le carte ricevute e date da chi accetta
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se lo scambio non esiste o non è rivolto al giocatore
	 * @throws ApiException              409 TRADE_NO_LONGER_VALID se non è PENDING ({@code reason} è lo stato,
	 *                                   anche {@code EXPIRED}), se i due non sono più amici
	 *                                   ({@code NO_LONGER_FRIENDS}) o se mancano le copie
	 *                                   ({@code CARD_NO_LONGER_AVAILABLE}, e lo scambio diventa INVALID)
	 */
	@Transactional(noRollbackFor = ApiException.class)
	public TradeAcceptResponseDto accept(String email, Long tradeId) {
		Player me = currentPlayer(email);
		// Scadenza in una transazione propria: se è scaduto resta EXPIRED e sotto si risponde 409 EXPIRED
		expirationService.expireTrade(tradeId);
		Trade trade = tradeRepo.findByIdAndRecipientId(tradeId, me.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Scambio non trovato"));
		Player proposer = trade.getProposer();

		// Lock sui due giocatori in ordine di id crescente (evita deadlock), poi sullo scambio
		lockPlayers(proposer.getId(), me.getId());
		entityManager.refresh(trade, LockModeType.PESSIMISTIC_WRITE);

		if (trade.getStatus() != TradeStatus.PENDING) {
			throw noLongerValid(trade.getStatus().name());
		}
		if (!areFriends(proposer, me)) {
			throw noLongerValid("NO_LONGER_FRIENDS");
		}

		// Copie scambiabili di entrambi, ricontrollate adesso
		Inventory proposerCopies = tradableCopies.inventoryOf(proposer);
		Inventory recipientCopies = tradableCopies.inventoryOf(me);
		List<TradeItem> offered = trade.itemsOf(TradeSide.OFFERED);
		List<TradeItem> requested = trade.itemsOf(TradeSide.REQUESTED);
		if (!enoughCopies(offered, proposerCopies) || !enoughCopies(requested, recipientCopies)) {
			trade.setStatus(TradeStatus.INVALID);
			trade.setInvalidReason(TradeInvalidReason.CARD_NO_LONGER_AVAILABLE);
			trade.setRespondedAt(LocalDateTime.now());
			tradeRepo.save(trade);
			// La riga resta salvata (noRollbackFor): il proposer viene avvisato come dopo un riciclo
			sseRegistry.sendAfterCommit(proposer.getId(), EVENT_TRADE_STATUS_CHANGED,
					new TradeEventDto(trade.getId(), TradeStatus.INVALID.name()));
			notificationService.notify(proposer, NotificationType.TRADE_INVALID, me, NotificationRefDto.trade(trade.getId()));
			throw noLongerValid(TradeInvalidReason.CARD_NO_LONGER_AVAILABLE.name());
		}

		// Trasferimento: si cambia il proprietario della riga, senza cancellarla
		// (PackOpeningCard ha una chiave esterna verso PlayerCard)
		transfer(offered, proposerCopies, me);
		transfer(requested, recipientCopies, proposer);

		trade.setStatus(TradeStatus.COMPLETED);
		trade.setRespondedAt(LocalDateTime.now());
		tradeRepo.save(trade);
		// Le carte ricevute possono completare il mazzo natale di uno dei due
		natalDeckService.checkCompletion(me.getId());
		natalDeckService.checkCompletion(proposer.getId());

		sseRegistry.sendAfterCommit(proposer.getId(), EVENT_TRADE_STATUS_CHANGED,
				new TradeEventDto(trade.getId(), TradeStatus.COMPLETED.name()));
		notificationService.notify(proposer, NotificationType.TRADE_ACCEPTED, me, NotificationRefDto.trade(trade.getId()));
		// Per chi accetta: riceve le carte offerte dal proposer e dà quelle richieste
		return new TradeAcceptResponseDto(toCards(offered), toCards(requested));
	}

	/**
	 * Rifiuta uno scambio ricevuto.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se lo scambio non esiste o non è rivolto al giocatore
	 * @throws ApiException              409 TRADE_NO_LONGER_VALID se non è più PENDING, con lo stato in {@code reason}
	 */
	@Transactional
	public void decline(String email, Long tradeId) {
		Player me = currentPlayer(email);
		expirationService.expireTrade(tradeId);
		Trade trade = tradeRepo.findByIdAndRecipientId(tradeId, me.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Scambio non trovato"));
		lock(trade);
		close(trade, TradeStatus.DECLINED);
		sseRegistry.sendAfterCommit(trade.getProposer().getId(), EVENT_TRADE_STATUS_CHANGED,
				new TradeEventDto(trade.getId(), TradeStatus.DECLINED.name()));
		notificationService.notify(trade.getProposer(), NotificationType.TRADE_DECLINED, me,
				NotificationRefDto.trade(trade.getId()));
	}

	/**
	 * Ritira uno scambio proposto.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se lo scambio non esiste o non è del giocatore
	 * @throws ApiException              409 TRADE_NO_LONGER_VALID se non è più PENDING, con lo stato in {@code reason}
	 */
	@Transactional
	public void withdraw(String email, Long tradeId) {
		Player me = currentPlayer(email);
		expirationService.expireTrade(tradeId);
		Trade trade = tradeRepo.findByIdAndProposerId(tradeId, me.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Scambio non trovato"));
		lock(trade);
		close(trade, TradeStatus.WITHDRAWN);
		sseRegistry.sendAfterCommit(trade.getRecipient().getId(), EVENT_TRADE_STATUS_CHANGED,
				new TradeEventDto(trade.getId(), TradeStatus.WITHDRAWN.name()));
		notificationService.notify(trade.getRecipient(), NotificationType.TRADE_WITHDRAWN, me,
				NotificationRefDto.trade(trade.getId()));
	}

	/**
	 * Invalida gli scambi che un riciclo ha lasciato scoperti (§4.4, D-023).
	 *
	 * <p>
	 * Diventano INVALID ({@code CARD_NO_LONGER_AVAILABLE}) gli scambi PENDING in cui la parte del giocatore
	 * contiene una carta riciclata e non è più coperta dalle sue copie scambiabili; l'altro giocatore viene
	 * avvisato. Il riciclo non è bloccato dagli scambi aperti: è lo stesso controllo di {@link #accept},
	 * fatto subito.
	 *
	 * <p>
	 * Va chiamato nella transazione del riciclo, con il giocatore già bloccato e le copie riciclate già
	 * scritte sul DB (flush): l'inventario le esclude grazie a {@code @SQLRestriction} su {@code PlayerCard}.
	 * {@link #accept} blocca entrambi i giocatori, quindi non può accettare in parallelo uno di questi scambi.
	 *
	 * @return gli id degli scambi invalidati, in ordine crescente
	 */
	@Transactional
	public List<Long> invalidateAfterRecycle(Player player, Set<Long> recycledCardIds) {
		if (recycledCardIds.isEmpty()) {
			return List.of();
		}
		List<Trade> pending = tradeRepo.findPendingInvolving(player.getId());
		if (pending.isEmpty()) {
			return List.of();
		}

		Inventory copies = tradableCopies.inventoryOf(player);
		List<Long> invalidated = new ArrayList<>();
		for (Trade trade : pending) {
			boolean proposer = trade.getProposer().getId().equals(player.getId());
			// La parte del giocatore: quello che offre se ha proposto, quello che gli è richiesto se l'ha ricevuto
			List<TradeItem> mySide = trade.itemsOf(proposer ? TradeSide.OFFERED : TradeSide.REQUESTED);
			boolean touched = mySide.stream()
					.anyMatch(item -> recycledCardIds.contains(item.getCardDefinition().getId()));
			if (!touched || enoughCopies(mySide, copies)) {
				continue;
			}

			trade.setStatus(TradeStatus.INVALID);
			trade.setInvalidReason(TradeInvalidReason.CARD_NO_LONGER_AVAILABLE);
			trade.setRespondedAt(LocalDateTime.now());
			tradeRepo.save(trade);
			invalidated.add(trade.getId());

			Player other = proposer ? trade.getRecipient() : trade.getProposer();
			sseRegistry.sendAfterCommit(other.getId(), EVENT_TRADE_STATUS_CHANGED,
					new TradeEventDto(trade.getId(), TradeStatus.INVALID.name()));
			notificationService.notify(other, NotificationType.TRADE_INVALID, player, NotificationRefDto.trade(trade.getId()));
		}
		return invalidated;
	}

	/**
	 * Rilegge lo scambio con il blocco: vede l'ultimo stato salvato (anche EXPIRED appena scritto dal
	 * job o da {@code expireTrade}) pure con REPEATABLE READ, e nessun altro lo cambia fino al commit.
	 */
	private void lock(Trade trade) {
		entityManager.refresh(trade, LockModeType.PESSIMISTIC_WRITE);
	}

	private void close(Trade trade, TradeStatus status) {
		if (trade.getStatus() != TradeStatus.PENDING) {
			throw noLongerValid(trade.getStatus().name());
		}
		trade.setStatus(status);
		trade.setRespondedAt(LocalDateTime.now());
		tradeRepo.save(trade);
	}

	// ------------------------------------------------------------- amicizia

	/** @throws ApiException 403 NOT_FRIENDS se i due giocatori non sono amici */
	private void requireFriends(Player me, Player other) {
		if (!areFriends(me, other)) {
			throw new ApiException(HttpStatus.FORBIDDEN, ApiErrorCode.NOT_FRIENDS, "Players are not friends");
		}
	}

	/**
	 * Amici vuol dire una riga {@code Friendship} ACCEPTED tra i due (§19): una sola riga per coppia,
	 * con l'id più basso in {@code playerLow}. Una richiesta ancora PENDING non basta.
	 */
	private boolean areFriends(Player first, Player second) {
		long lowId = Math.min(first.getId(), second.getId());
		long highId = Math.max(first.getId(), second.getId());
		return friendshipRepo
				.findByPlayerLowIdAndPlayerHighIdAndStatus(lowId, highId, FriendshipStatus.ACCEPTED)
				.isPresent();
	}

	// -------------------------------------------------------------- controlli

	/** @throws IllegalArgumentException 400 VALIDATION_ERROR se un {@code cardId} è ripetuto o ha quantità minore di 1 */
	private void requireWellFormed(List<TradeCardDto> cards, String side) {
		Set<Long> seen = new HashSet<>();
		for (TradeCardDto card : cards) {
			if (card.quantity() < 1) {
				throw new IllegalArgumentException(side + ": quantity must be at least 1");
			}
			if (!seen.add(card.cardId())) {
				throw new IllegalArgumentException(side + ": card " + card.cardId() + " is listed more than once");
			}
		}
	}

	/** @throws ApiException 422 TRADE_SIZE se la somma delle quantità del lato non sta tra 1 e 5 */
	private void requireSize(List<TradeCardDto> cards, String side) {
		int total = cards.stream().mapToInt(TradeCardDto::quantity).sum();
		if (total < MIN_CARDS_PER_SIDE || total > MAX_CARDS_PER_SIDE) {
			throw unprocessable(ApiErrorCode.TRADE_SIZE,
					side + ": between " + MIN_CARDS_PER_SIDE + " and " + MAX_CARDS_PER_SIDE + " cards per side");
		}
	}

	private boolean enoughCopies(List<TradeItem> items, Inventory owner) {
		return items.stream().allMatch(item -> item.getQuantity() <= owner.tradableCopies(item.getCardDefinition().getId()));
	}

	/** Cambia il proprietario delle copie senza cancellarle: {@code PackOpeningCard} le referenzia. */
	private void transfer(List<TradeItem> items, Inventory from, Player to) {
		for (TradeItem item : items) {
			for (PlayerCard copy : from.pickCopiesToGive(item.getCardDefinition().getId(), item.getQuantity())) {
				copy.setPlayer(to);
				// Per chi la riceve è una carta nuova (badge "Nuova" nella collezione)
				copy.setUnseen(true);
			}
		}
	}

	private void lockPlayers(Long firstId, Long secondId) {
		playerRepo.findByForUpdate(Math.min(firstId, secondId));
		playerRepo.findByForUpdate(Math.max(firstId, secondId));
	}

	private ApiException unprocessable(ApiErrorCode code, String message) {
		return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, code, message);
	}

	/** 409 TRADE_NO_LONGER_VALID con il motivo in {@code fieldErrors.reason}. */
	private ApiException noLongerValid(String reason) {
		return new ApiException(HttpStatus.CONFLICT, ApiErrorCode.TRADE_NO_LONGER_VALID,
				"The trade is no longer valid: " + reason, Map.of("reason", List.of(reason)));
	}

	// ---------------------------------------------------------------- risposte

	private TradeItemDto toItem(Trade trade, Player viewer) {
		View view = viewOf(trade, viewer);
		return new TradeItemDto(trade.getId(), trade.getStatus(), view.direction(),
				PlayerReferenceDto.from(view.counterpart()), toCards(view.give()), toCards(view.receive()),
				trade.getCreatedAt(), trade.getExpiresAt(), trade.getInvalidReason());
	}

	private TradeDetailDto toDetail(Trade trade, Player viewer, Inventory viewerCopies) {
		View view = viewOf(trade, viewer);
		List<TradeDetailDto.ReceiveConsequence> receive = view.receive().stream()
				.map(item -> new TradeDetailDto.ReceiveConsequence(item.getCardDefinition().getId(),
						viewerCopies.quantity(item.getCardDefinition().getId()) == 0))
				.toList();
		List<TradeDetailDto.GiveConsequence> give = view.give().stream()
				.map(item -> new TradeDetailDto.GiveConsequence(item.getCardDefinition().getId(),
						viewerCopies.quantity(item.getCardDefinition().getId()) - item.getQuantity() <= 0))
				.toList();
		return new TradeDetailDto(trade.getId(), trade.getStatus(), view.direction(),
				PlayerReferenceDto.from(view.counterpart()), toCards(view.give()), toCards(view.receive()),
				trade.getCreatedAt(), trade.getExpiresAt(), trade.getInvalidReason(),
				new TradeDetailDto.Consequences(receive, give));
	}

	/** {@code give} e {@code receive} sempre dal punto di vista di chi guarda. */
	private record View(String direction, Player counterpart, List<TradeItem> give, List<TradeItem> receive) {
	}

	private View viewOf(Trade trade, Player viewer) {
		if (trade.getProposer().getId().equals(viewer.getId())) {
			return new View("SENT", trade.getRecipient(),
					trade.itemsOf(TradeSide.OFFERED), trade.itemsOf(TradeSide.REQUESTED));
		}
		return new View("RECEIVED", trade.getProposer(),
				trade.itemsOf(TradeSide.REQUESTED), trade.itemsOf(TradeSide.OFFERED));
	}

	private List<TradeCardDto> toCards(List<TradeItem> items) {
		return items.stream()
				.map(item -> new TradeCardDto(item.getCardDefinition().getId(), item.getQuantity()))
				.toList();
	}

	private Map<Long, CardDefinition> cardsById(List<TradeCardDto> give, List<TradeCardDto> receive) {
		List<Long> ids = new ArrayList<>();
		give.forEach(card -> ids.add(card.cardId()));
		receive.forEach(card -> ids.add(card.cardId()));
		return cardDefinitionRepo.findAllById(ids).stream()
				.collect(Collectors.toMap(CardDefinition::getId, Function.identity()));
	}

	private Player currentPlayer(String email) {
		return playerRepo.findByAppUserEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
	}
}
