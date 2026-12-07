package com.l9_anagrams.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.shop.PackOpeningResponseDto;
import com.l9_anagrams.dto.shop.PackOpeningResponseDto.OpenedCardDto;
import com.l9_anagrams.dto.shop.ShopPacksResponseDto;
import com.l9_anagrams.dto.shop.ShopPacksResponseDto.PackDto;
import com.l9_anagrams.dto.shop.SunCounterDto;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.PackDefinition;
import com.l9_anagrams.entity.PackOpening;
import com.l9_anagrams.entity.PackOpeningCard;
import com.l9_anagrams.entity.PackSlot;
import com.l9_anagrams.entity.PackStarOdds;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.enums.CardRarity;
import com.l9_anagrams.enums.PackGuarantee;
import com.l9_anagrams.enums.PackPurchaseLimit;
import com.l9_anagrams.enums.PackSlotType;
import com.l9_anagrams.enums.PackUnavailableReason;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.PackDefinitionRepo;
import com.l9_anagrams.repo.PackOpeningRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.service.PackDrawer.DrawResult;
import com.l9_anagrams.service.PackDrawer.DrawnCard;

/**
 * Negozio dei pacchetti (contratto §6).
 *
 * <p>
 * Il giocatore si identifica per id: è l'userId del token, uguale a {@code player.id} ({@code @MapsId}).
 */
@Service
public class ShopService {

	private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 64;

	private final PlayerRepo playerRepo;
	private final PackDefinitionRepo packDefinitionRepo;
	private final PackOpeningRepo packOpeningRepo;
	private final CardDefinitionRepo cardDefinitionRepo;
	private final PlayerCardRepo playerCardRepo;
	private final PackDrawer packDrawer;
	private final RandomGenerator random;
	private final LunarCalendar lunarCalendar;
	private final NatalDeckService natalDeckService;

	public ShopService(
			PlayerRepo playerRepo,
			PackDefinitionRepo packDefinitionRepo,
			PackOpeningRepo packOpeningRepo,
			CardDefinitionRepo cardDefinitionRepo,
			PlayerCardRepo playerCardRepo,
			PackDrawer packDrawer,
			RandomGenerator random,
			LunarCalendar lunarCalendar,
			NatalDeckService natalDeckService) {
		this.playerRepo = playerRepo;
		this.packDefinitionRepo = packDefinitionRepo;
		this.packOpeningRepo = packOpeningRepo;
		this.cardDefinitionRepo = cardDefinitionRepo;
		this.playerCardRepo = playerCardRepo;
		this.packDrawer = packDrawer;
		this.random = random;
		this.lunarCalendar = lunarCalendar;
		this.natalDeckService = natalDeckService;
	}

	/**
	 * Pacchetti in vendita con saldo, contatore del Sole e, per ognuno, se si può comprare ora e perché no.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore non esiste
	 */
	@Transactional(readOnly = true)
	public ShopPacksResponseDto listPacks(Long playerId) {
		Player player = playerRepo.findById(playerId).orElseThrow(ShopService::playerNotFound);
		Instant now = lunarCalendar.now();
		LunarCycle cycle = lunarCalendar.cycleAt(now);
		List<PackDto> packs = packDefinitionRepo.findByActiveTrueOrderBySortOrderAsc().stream()
				.map(pack -> toPackDto(pack, player, now, cycle, lastOpenedAt(playerId, pack)))
				.toList();
		return new ShopPacksResponseDto(player.getCredits(), sunCounter(player.getPityCounter()), packs);
	}

	/**
	 * Compra e apre un pacchetto nella stessa transazione: se qualcosa fallisce, crediti e collezione
	 * restano come prima.
	 *
	 * <p>
	 * La stessa {@code Idempotency-Key} restituisce l'apertura già fatta, senza un nuovo addebito.
	 * Il limite {@code ONCE_PER_LUNAR_CYCLE} si controlla dopo il lock sul giocatore, quindi due acquisti
	 * concorrenti non lo superano; se l'acquisto fallisce il limite non si consuma.
	 *
	 * @param idempotencyKey header {@code Idempotency-Key}, da 1 a 64 caratteri
	 * @throws IllegalArgumentException  400 VALIDATION_ERROR se manca la {@code Idempotency-Key} o è troppo lunga
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore o il pacchetto in vendita non esistono
	 * @throws ConflictException         409 CONFLICT se la {@code Idempotency-Key} è già usata per un altro pacchetto
	 * @throws ConflictException         409 NOT_YET_RELEASED se il pacchetto non è ancora uscito
	 * @throws ApiException              409 LIMIT_REACHED se è già stato aperto in questo ciclo lunare,
	 *                                   con {@code availableAgainAt}
	 * @throws ConflictException         409 INSUFFICIENT_CREDITS se il saldo non basta
	 */
	@Transactional
	public PackOpeningResponseDto purchase(Long playerId, String code, String idempotencyKey) {
		String key = requireIdempotencyKey(idempotencyKey);

		// Lock sul giocatore: le richieste dello stesso giocatore (anche un doppio clic) passano una alla volta
		Player player = playerRepo.findByForUpdate(playerId).orElseThrow(ShopService::playerNotFound);

		PackOpening previous = packOpeningRepo.findByPlayerIdAndIdempotencyKey(playerId, key).orElse(null);
		if (previous != null) {
			if (!previous.getPack().getCode().equals(code)) {
				throw new ConflictException("Idempotency-Key già usata per un altro pacchetto");
			}
			// Stesso tentativo ripetuto: stessa apertura, nessun nuovo addebito
			return toResponse(previous);
		}

		PackDefinition pack = packDefinitionRepo.findByCodeAndActiveTrue(code)
				.orElseThrow(() -> new ResourceNotFoundException("Pacchetto non trovato"));
		Instant now = lunarCalendar.now();
		Unavailability unavailable = unavailability(pack, player, now, lunarCalendar.cycleAt(now),
				lastOpenedAt(playerId, pack));
		if (unavailable != null) {
			throw unavailableException(unavailable, pack, player);
		}

		Map<CardRarity, BigDecimal> starOdds = starOdds(pack);
		requireValidStarOdds(pack, starOdds);

		Map<CardRarity, List<CardDefinition>> pool = cardDefinitionRepo.findByActiveTrue().stream()
				.collect(Collectors.groupingBy(CardRarity::of, () -> new EnumMap<>(CardRarity.class), Collectors.toList()));
		Set<Long> owned = new HashSet<>(playerCardRepo.findOwnedCardDefinitionIds(playerId));

		DrawResult draw = packDrawer.draw(pack.getSlots(), starOdds, pool, owned, player.getPityCounter(), random);

		List<PlayerCard> copies = playerCardRepo.saveAll(draw.cards().stream()
				.map(drawn -> PlayerCard.received(player, drawn.card()))
				.toList());

		player.setCredits(player.getCredits() - pack.getPrice());
		player.setPityCounter(draw.pityAfter());

		PackOpening opening = new PackOpening();
		opening.setPlayer(player);
		opening.setPack(pack);
		opening.setIdempotencyKey(key);
		opening.setPricePaid(pack.getPrice());
		opening.setBalanceAfter(player.getCredits());
		opening.setSunCounterAfter(draw.pityAfter());
		opening.setSunFound(draw.sunFound());
		// stesso orologio del ciclo lunare: il limite confronta openedAt con il ciclo
		opening.setOpenedAt(now);

		// Nuova = non posseduta prima e non già uscita in questo pacchetto
		Set<Long> seen = new HashSet<>(owned);
		for (int i = 0; i < draw.cards().size(); i++) {
			DrawnCard drawn = draw.cards().get(i);
			PackOpeningCard card = new PackOpeningCard();
			card.setOpening(opening);
			card.setSlotNumber(drawn.slotNumber());
			card.setSlotType(drawn.slotType());
			card.setCardDefinition(drawn.card());
			card.setPlayerCard(copies.get(i));
			card.setNewCard(seen.add(drawn.card().getId()));
			opening.getCards().add(card);
		}
		PackOpeningResponseDto response = toResponse(packOpeningRepo.save(opening));
		// Le carte nuove possono completare il mazzo natale (crediti a parte, con l'evento SSE)
		natalDeckService.checkCompletion(playerId);
		return response;
	}

	/**
	 * Riepilogo di un'apertura, per riprendere un'animazione interrotta.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se l'apertura non esiste o è di un altro giocatore
	 */
	@Transactional(readOnly = true)
	public PackOpeningResponseDto getOpening(Long playerId, Long openingId) {
		return packOpeningRepo.findByIdAndPlayerId(openingId, playerId)
				.map(ShopService::toResponse)
				.orElseThrow(() -> new ResourceNotFoundException("Apertura non trovata"));
	}

	// --- catalogo ---------------------------------------------------------------

	private PackDto toPackDto(PackDefinition pack, Player player, Instant now, LunarCycle cycle,
			Instant lastOpenedAt) {
		Unavailability unavailable = unavailability(pack, player, now, cycle, lastOpenedAt);
		return new PackDto(
				pack.getCode(),
				pack.getName(),
				pack.getRole(),
				pack.getPrice(),
				pack.getSlots().size(),
				pack.getSlots().stream().map(PackSlot::getSlotType).toList(),
				starOdds(pack),
				guarantees(pack),
				pack.getPurchaseLimit() == PackPurchaseLimit.NONE ? null : pack.getPurchaseLimit(),
				unavailable == null,
				unavailable == null ? null : unavailable.reason(),
				unavailable == null ? null : unavailable.availableAgainAt());
	}

	/** Ricavate dagli slot: non possono promettere ciò che il pacchetto non contiene. */
	static List<PackGuarantee> guarantees(PackDefinition pack) {
		Set<PackSlotType> types = pack.getSlots().stream()
				.map(PackSlot::getSlotType)
				.collect(Collectors.toCollection(() -> EnumSet.noneOf(PackSlotType.class)));
		List<PackGuarantee> guarantees = new ArrayList<>();
		if (types.contains(PackSlotType.STAR)) {
			guarantees.add(PackGuarantee.SUN_WITHIN_10_STARS);
			guarantees.add(PackGuarantee.NO_DUPLICATE_EPIC_LEGENDARY);
		}
		if (types.contains(PackSlotType.EPIC)) {
			guarantees.add(PackGuarantee.EPIC);
		}
		if (types.contains(PackSlotType.LEGENDARY)) {
			guarantees.add(PackGuarantee.LEGENDARY);
		}
		if (types.contains(PackSlotType.ASCENDANT)) {
			guarantees.add(PackGuarantee.ASCENDANT);
		}
		return guarantees;
	}

	/** Ultima apertura del pacchetto da parte del giocatore, solo se il pacchetto ha un limite per ciclo. */
	private Instant lastOpenedAt(Long playerId, PackDefinition pack) {
		if (pack.getPurchaseLimit() != PackPurchaseLimit.ONCE_PER_LUNAR_CYCLE) {
			return null;
		}
		return packOpeningRepo.findFirstByPlayerIdAndPackIdOrderByOpenedAtDesc(playerId, pack.getId())
				.map(PackOpening::getOpenedAt)
				.orElse(null);
	}

	/**
	 * Motivo per cui il pacchetto non si compra ora, nell'ordine: uscita, limite del ciclo, saldo.
	 *
	 * @param cycle        ciclo lunare in corso
	 * @param lastOpenedAt ultima apertura del pacchetto da parte del giocatore, {@code null} se mai aperto
	 * @return {@code null} se si può comprare
	 */
	static Unavailability unavailability(PackDefinition pack, Player player, Instant now, LunarCycle cycle,
			Instant lastOpenedAt) {
		if (pack.getReleasedAt() != null && pack.getReleasedAt().isAfter(now)) {
			return new Unavailability(PackUnavailableReason.NOT_YET_RELEASED, pack.getReleasedAt());
		}
		if (pack.getPurchaseLimit() == PackPurchaseLimit.ONCE_PER_LUNAR_CYCLE
				&& lastOpenedAt != null && cycle.contains(lastOpenedAt)) {
			// di nuovo disponibile alla prossima luna piena, inizio del ciclo successivo
			return new Unavailability(PackUnavailableReason.LIMIT_REACHED, cycle.end());
		}
		if (player.getCredits() < pack.getPrice()) {
			return new Unavailability(PackUnavailableReason.INSUFFICIENT_CREDITS, null);
		}
		return null;
	}

	private static RuntimeException unavailableException(
			Unavailability unavailable, PackDefinition pack, Player player) {
		return switch (unavailable.reason()) {
			case INSUFFICIENT_CREDITS -> new ConflictException(ApiErrorCode.INSUFFICIENT_CREDITS,
					"Crediti insufficienti: mancano " + (pack.getPrice() - player.getCredits()));
			// availableAgainAt in fieldErrors, come il reason di TRADE_NO_LONGER_VALID
			case LIMIT_REACHED -> new ApiException(HttpStatus.CONFLICT, ApiErrorCode.LIMIT_REACHED,
					"Pacchetto già aperto in questo ciclo lunare",
					Map.of("availableAgainAt", List.of(unavailable.availableAgainAt().toString())));
			case NOT_YET_RELEASED -> new ConflictException(ApiErrorCode.NOT_YET_RELEASED,
					"Pacchetto non ancora disponibile");
		};
	}

	private static Map<CardRarity, BigDecimal> starOdds(PackDefinition pack) {
		Map<CardRarity, BigDecimal> odds = new EnumMap<>(CardRarity.class);
		for (PackStarOdds row : pack.getStarOdds()) {
			odds.put(row.getRarity(), row.getProbability().stripTrailingZeros());
		}
		return odds;
	}

	/**
	 * Un errore di configurazione del backoffice non deve far pagare un pacchetto pescato male.
	 *
	 * @throws IllegalStateException se le probabilità della Stella non sommano a 1
	 */
	private static void requireValidStarOdds(PackDefinition pack, Map<CardRarity, BigDecimal> odds) {
		boolean hasStar = pack.getSlots().stream().anyMatch(slot -> slot.getSlotType().isStar());
		if (!hasStar) {
			return;
		}
		BigDecimal sum = odds.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
		if (sum.compareTo(BigDecimal.ONE) != 0) {
			throw new IllegalStateException(
					"Le probabilità della Stella di " + pack.getCode() + " sommano a " + sum + " invece di 1");
		}
	}

	// --- risposte ---------------------------------------------------------------

	private static PackOpeningResponseDto toResponse(PackOpening opening) {
		List<OpenedCardDto> cards = opening.getCards().stream()
				.map(card -> new OpenedCardDto(
						card.getSlotNumber(),
						card.getSlotType(),
						card.getCardDefinition().getId(),
						card.isNewCard(),
						CardRarity.of(card.getCardDefinition()).getRecycleValue()))
				.toList();
		return new PackOpeningResponseDto(
				opening.getId(),
				cards,
				opening.getBalanceAfter(),
				sunCounter(opening.getSunCounterAfter()),
				opening.isSunFound());
	}

	private static SunCounterDto sunCounter(int done) {
		return new SunCounterDto(done, PackDrawer.SUN_GUARANTEE_STARS);
	}

	private static String requireIdempotencyKey(String key) {
		String trimmed = key == null ? "" : key.trim();
		if (trimmed.isEmpty() || trimmed.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
			// IllegalArgumentException → 400 VALIDATION_ERROR (GlobalExceptionHandler)
			throw new IllegalArgumentException(
					"Header Idempotency-Key obbligatorio (1-" + MAX_IDEMPOTENCY_KEY_LENGTH + " caratteri)");
		}
		return trimmed;
	}

	private static ResourceNotFoundException playerNotFound() {
		return new ResourceNotFoundException("Giocatore non trovato");
	}

	record Unavailability(PackUnavailableReason reason, Instant availableAgainAt) {
	}
}
