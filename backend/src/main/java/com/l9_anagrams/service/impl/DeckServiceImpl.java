package com.l9_anagrams.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.DeckValidationDto;
import com.l9_anagrams.dto.deck.DeckListResponse;
import com.l9_anagrams.dto.deck.DeckListResponse.DeckSummary;
import com.l9_anagrams.dto.deck.DeckResponse;
import com.l9_anagrams.dto.deck.DeckResponse.DeckProblem;
import com.l9_anagrams.dto.deck.DeckResponse.EffectiveStats;
import com.l9_anagrams.dto.deck.DeckCandidatesResponse;
import com.l9_anagrams.dto.deck.DeckCandidatesResponse.Candidate;
import com.l9_anagrams.dto.deck.DeckSaveRequest;
import com.l9_anagrams.dto.deck.DeckValidateResponse;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.DeckSlot;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.exception.RuleViolationException;
import com.l9_anagrams.integration.engine.client.EngineClient;
import com.l9_anagrams.integration.engine.dto.DeckSnapshot;
import com.l9_anagrams.integration.engine.dto.DeckValidationResult;
import com.l9_anagrams.integration.engine.exception.EngineClientException;
import com.l9_anagrams.integration.engine.exception.EngineErrors;
import com.l9_anagrams.integration.engine.mapper.DeckSnapshotMapper;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.DeckRepo;
import com.l9_anagrams.repo.PlayerCardRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.service.DeckService;

import lombok.RequiredArgsConstructor;

/**
 * Mazzi del giocatore (contratto §5, fino a 3 mazzi in fase 1).
 *
 * Il backend controlla solo i dati dell'utente: giocatore dal token, proprietà del mazzo,
 * limite di 3, possesso delle carte (V6) e tipo di carta per chiave (INVALID_SLOT).
 * Le regole di gioco (valid, problems, elementBalance) e le statistiche effettive le decide
 * l'engine: il backend non ripete le regole.
 */
@Service
@RequiredArgsConstructor
public class DeckServiceImpl implements DeckService {

	private final DeckRepo deckRepo;
	private final PlayerRepo playerRepo;
	private final PlayerCardRepo playerCardRepo;
	private final EngineClient engineClient;
	private final DeckSnapshotMapper deckSnapshotMapper;
	private final CardDefinitionRepo cardDefinitionRepo;

	// ------------------------------------------------------------------ lettura

	@Override
	@Transactional(readOnly = true)
	public DeckListResponse listDecks(String email) {
		Player player = currentPlayer(email);
		List<DeckSummary> items = deckRepo.findByPlayerId(player.getId()).stream()
				.sorted(Comparator.comparing(Deck::getUpdatedAt).reversed())
				.map(this::toSummary)
				.toList();
		return new DeckListResponse(items, MAX_DECKS);
	}

	@Override
	@Transactional(readOnly = true)
	public DeckResponse getDeck(String email, Long deckId) {
		Player player = currentPlayer(email);
		return toResponse(ownedDeck(deckId, player));
	}

	// ---------------------------------------------------------------- scrittura

	@Override
	@Transactional
	public DeckResponse createDeck(String email, DeckSaveRequest request) {
		Player player = currentPlayer(email);
		// Blocca la riga del giocatore: due creazioni in parallelo non superano il limite
		lockPlayer(player);
		if (deckRepo.countByPlayerId(player.getId()) >= MAX_DECKS) {
			throw new ConflictException(ApiErrorCode.DECK_LIMIT_REACHED,
					"Puoi avere al massimo " + MAX_DECKS + " mazzi");
		}

		Deck deck = new Deck();
		deck.setPlayer(player);
		apply(deck, request, resolveSlots(player, request.slots()));
		return toResponse(deckRepo.saveAndFlush(deck));
	}

	@Override
	@Transactional
	public DeckResponse updateDeck(String email, Long deckId, DeckSaveRequest request) {
		Player player = currentPlayer(email);
		// TODO riciclo (§4.4): qui il giocatore non viene bloccato, a differenza di createDeck e di
		// PlayerCardServiceImpl.recycle. Se un salvataggio e un riciclo arrivano insieme, il riciclo
		// può scegliere una copia che questo salvataggio sta mettendo nel Cielo: il mazzo finirebbe
		// per puntare a una copia riciclata. Soluzione: chiamare lockPlayer(player) prima di resolveSlots.
		Deck deck = ownedDeck(deckId, player);
		apply(deck, request, resolveSlots(player, request.slots()));
		// saveAndFlush: version e updatedAt aggiornati prima di costruire la risposta
		return toResponse(deckRepo.saveAndFlush(deck));
	}

	@Override
	@Transactional
	public void deleteDeck(String email, Long deckId) {
		Player player = currentPlayer(email);
		lockPlayer(player);
		Deck deck = ownedDeck(deckId, player);
		if (deckRepo.countByPlayerId(player.getId()) <= 1) {
			throw new ConflictException(ApiErrorCode.LAST_DECK, "Non puoi cancellare il tuo unico mazzo");
		}
		// TODO: quando esisteranno le sfide, impedire la cancellazione di un mazzo
		// usato in una sfida in attesa
		deckRepo.delete(deck);
	}

	// ------------------------------------------------------------- validazione

	/**
	 * Usata dalle sfide (ChallengeDeckService) prima di salvare il mazzo nella sfida.
	 * Stesse regole della risposta del mazzo: violations contiene i codici dei problemi,
	 * ad esempio "V8: ELEMENT_MISSING EARTH" o "V4: PLANET_MISSING SOLE".
	 */
	@Override
	@Transactional(readOnly = true)
	public DeckValidationDto validateDeck(Player player, Deck deck) {
		Validation validation = validate(deck);
		List<String> violations = validation.problems().stream()
				.map(problem -> problem.rule() + ": " + problem.code()
						+ (problem.element() == null ? "" : " " + problem.element())
						+ (problem.planet() == null ? "" : " " + problem.planet()))
				.toList();
		return new DeckValidationDto(validation.valid(), violations);
	}

	/**
	 * Valida un Cielo senza salvarlo (§5.4): stessi controlli di PUT (V6 CARD_NOT_OWNED e
	 * INVALID_SLOT danno 422), poi l'esito dell'engine. Non crea né modifica mazzi: il mazzo esiste
	 * solo in memoria. In più di GET aggiunge V1 FACTION_MISSING se manca la Fazione.
	 */
	@Override
	@Transactional(readOnly = true)
	public DeckValidateResponse validateDraft(String email, DeckSaveRequest request) {
		Player player = currentPlayer(email);
		ResolvedSlots resolved = resolveSlots(player, request.slots());
		CardDefinition ascendant = resolved.ascendant() == null ? null : resolved.ascendant().getCardDefinition();
		List<CardDefinition> cards = resolved.cards().stream()
				.sorted(Comparator.comparing(PlayerCard::getId))
				.map(PlayerCard::getCardDefinition)
				.toList();

		Validation validation = validate(snapshotOf(ascendant, cards));
		List<DeckProblem> problems = new ArrayList<>();
		if (player.getGod() == null) {
			problems.add(new DeckProblem("V1", FACTION_MISSING, null, null));
		}
		problems.addAll(validation.problems());
		boolean valid = validation.valid() && player.getGod() != null;
		return new DeckValidateResponse(valid, problems, validation.elementBalance());
	}

	/** Codice di V1, lo stesso delle sfide (ChallengeDeckService). */
	static final String FACTION_MISSING = "FACTION_MISSING";

	/** Esito delle regole di gioco, già nel vocabolario della risposta del mazzo. */
	private record Validation(boolean valid, List<DeckProblem> problems, Map<SignType, Integer> elementBalance) {
	}

	/**
	 * Le regole di gioco (V2, V3, V4, V8) le decide l'engine, a ogni lettura e salvataggio.
	 * Se l'engine non risponde la richiesta fallisce con 503 ENGINE_UNAVAILABLE: in un
	 * salvataggio la transazione viene annullata e il mazzo non viene salvato.
	 */
	private Validation validate(Deck deck) {
		return validate(deckSnapshotMapper.toSnapshot(deck));
	}

	private Validation validate(DeckSnapshot snapshot) {
		DeckValidationResult result;
		try {
			result = engineClient.validateDeck(snapshot);
		} catch (EngineClientException exception) {
			throw EngineErrors.toApiException(exception);
		}
		List<DeckProblem> problems = result.problems().stream()
				.map(problem -> new DeckProblem(problem.rule(), problem.code(), problem.element(),
						problem.planet() == null ? null : slotOfPlanet(problem.planet())))
				.toList();
		return new Validation(result.valid(), problems, result.elementBalance());
	}

	/** Il pianeta indicato dall'engine ("SOLE") è la chiave dello slot del contratto. */
	private DeckSlot slotOfPlanet(String planet) {
		try {
			DeckSlot slot = DeckSlot.valueOf(planet);
			if (slot.isPlanet()) {
				return slot;
			}
		} catch (IllegalArgumentException ignored) {
			// gestito sotto
		}
		throw EngineErrors.invalidResponse("Engine returned an unknown planet: " + planet);
	}

	// ---------------------------------------------------------------- candidate

	/**
	 * Carte per uno slot di un Cielo salvato (§5.3), con l'anteprima: statistiche effettive in questo
	 * Cielo, equilibrio degli elementi e regole che la scelta farebbe violare. Tutto dall'engine;
	 * il Cielo salvato non cambia.
	 *
	 * Senza includeMissing solo le carte possedute. Con includeMissing anche le altre carte attive del
	 * catalogo, con owned=false: servono a pianificare, il salvataggio le rifiuta (422 CARD_NOT_OWNED).
	 */
	@Override
	@Transactional(readOnly = true)
	public DeckCandidatesResponse candidates(String email, Long deckId, DeckSlot slot, boolean includeMissing) {
		Player player = currentPlayer(email);
		Deck deck = ownedDeck(deckId, player);
		Set<Long> ownedIds = new HashSet<>(playerCardRepo.findOwnedCardDefinitionIds(player.getId()));

		List<CardDefinition> fits = cardDefinitionRepo.findAll().stream()
				.filter(card -> fitsSlot(card, slot))
				// Una carta disattivata dal backoffice resta utilizzabile da chi la possiede
				.filter(card -> ownedIds.contains(card.getId()) || (includeMissing && card.isActive()))
				.sorted(Comparator.comparing(CardDefinition::getNumber, Comparator.nullsLast(Comparator.naturalOrder()))
						.thenComparing(CardDefinition::getId))
				.toList();
		if (fits.isEmpty()) {
			return new DeckCandidatesResponse(slot, List.of());
		}

		CardDefinition ascendant = deck.getAscendant() == null ? null : deck.getAscendant().getCardDefinition();
		List<CardDefinition> creatures = creaturesOf(deck);
		Set<DeckProblem> problemsBefore = new HashSet<>(validate(snapshotOf(ascendant, creatures)).problems());
		God god = player.getGod();

		List<Candidate> items = new ArrayList<>(fits.size());
		if (slot == DeckSlot.ASCENDANT) {
			for (CardDefinition candidate : fits) {
				Validation after = validate(snapshotOf(candidate, creatures));
				items.add(new Candidate(candidate.getId(), ownedIds.contains(candidate.getId()), null,
						boostedBy(god, candidate, creatures), after.elementBalance(),
						newlyViolated(problemsBefore, after)));
			}
		} else {
			// Le statistiche di una carta dipendono da Fazione, Ascendente e carta, non dalle altre:
			// una sola chiamata per tutte le candidate
			List<EffectiveStats> stats = stats(god, ascendant, fits);
			List<CardDefinition> others = creatures.stream()
					.filter(card -> slotOf(card) != slot)
					.toList();
			for (int i = 0; i < fits.size(); i++) {
				CardDefinition candidate = fits.get(i);
				List<CardDefinition> withCandidate = new ArrayList<>(others);
				withCandidate.add(candidate);
				Validation after = validate(snapshotOf(ascendant, withCandidate));
				items.add(new Candidate(candidate.getId(), ownedIds.contains(candidate.getId()), stats.get(i),
						null, after.elementBalance(), newlyViolated(problemsBefore, after)));
			}
		}
		return new DeckCandidatesResponse(slot, items);
	}

	private boolean fitsSlot(CardDefinition card, DeckSlot slot) {
		if (slot == DeckSlot.ASCENDANT) {
			return card.getType() == CardType.ASCENDANT;
		}
		return isCreature(card) && slotOf(card) == slot;
	}

	/** Carte del Cielo che ricevono il bonus di questo Ascendente, secondo l'engine. */
	private List<Long> boostedBy(God god, CardDefinition ascendant, List<CardDefinition> creatures) {
		if (creatures.isEmpty()) {
			return List.of();
		}
		List<EffectiveStats> stats = stats(god, ascendant, creatures);
		Set<Long> boosted = new LinkedHashSet<>();
		for (int i = 0; i < creatures.size(); i++) {
			boolean fromAscendant = stats.get(i).atk().stream()
					.anyMatch(contribution -> contribution.source() == DeckResponse.StatSource.ASCENDANT)
					|| stats.get(i).def().stream()
							.anyMatch(contribution -> contribution.source() == DeckResponse.StatSource.ASCENDANT);
			if (fromAscendant) {
				boosted.add(creatures.get(i).getId());
			}
		}
		return boosted.stream().sorted().toList();
	}

	/** Regole con almeno un problema che il Cielo attuale non ha, in ordine di regola (V2, V3, V4, V8). */
	private static List<String> newlyViolated(Set<DeckProblem> before, Validation after) {
		return after.problems().stream()
				.filter(problem -> !before.contains(problem))
				.map(DeckProblem::rule)
				.distinct()
				.sorted()
				.toList();
	}

	// --------------------------------------------------------- statistiche effettive

	/** Le creature del Cielo, dalla copia più vecchia: la stessa richiesta dà sempre la stessa risposta. */
	private List<CardDefinition> creaturesOf(Deck deck) {
		return deck.getPlayerCards().stream()
				.sorted(Comparator.comparing(PlayerCard::getId))
				.map(PlayerCard::getCardDefinition)
				.filter(this::isCreature)
				.toList();
	}

	private DeckSnapshot snapshotOf(CardDefinition ascendant, List<CardDefinition> creatures) {
		return new DeckSnapshot(
				Optional.ofNullable(ascendant).map(deckSnapshotMapper::toAscendant),
				creatures.stream()
						.filter(this::isCreature)
						.map(deckSnapshotMapper::toCreatureCard)
						.toList());
	}

	/**
	 * Bonus fissi delle carte (Fazione, Ascendente, elemento, Casa I), uno per carta e nello stesso
	 * ordine. Li calcola l'engine con le abilità della partita: se non risponde, 503 ENGINE_UNAVAILABLE.
	 */
	private List<EffectiveStats> stats(God god, CardDefinition ascendant, List<CardDefinition> creatures) {
		List<EffectiveStats> stats;
		try {
			stats = engineClient.deckStats(god, snapshotOf(ascendant, creatures));
		} catch (EngineClientException exception) {
			throw EngineErrors.toApiException(exception);
		}
		if (stats == null || stats.size() != creatures.size()) {
			throw EngineErrors.invalidResponse("Engine returned stats for a different number of cards");
		}
		return stats;
	}

	// ------------------------------------------------------- giocatore e mazzo

	private Player currentPlayer(String email) {
		return playerRepo.findByAppUserEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
	}

	private void lockPlayer(Player player) {
		playerRepo.findByForUpdate(player.getId());
	}

	/** Mazzo inesistente o di un altro giocatore: in entrambi i casi 404 (contratto §1). */
	private Deck ownedDeck(Long deckId, Player player) {
		return deckRepo.findByIdAndPlayerId(deckId, player.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Mazzo non trovato"));
	}

	// ----------------------------------------------------- dagli slot alle carte

	/** Carte scelte dalla richiesta, già tradotte in copie possedute. */
	private record ResolvedSlots(PlayerCard ascendant, Set<PlayerCard> cards) {
	}

	/**
	 * Traduce gli id del catalogo (CardDefinition) in copie possedute (PlayerCard).
	 *
	 * Il mazzo non salva gli slot: è un Ascendente più un insieme di carte. Una creatura nella
	 * chiave di un altro pianeta non è un errore: si salva, e l'engine la segnala come problema
	 * (V4: ad esempio 2 Lune e 0 Soli). Il mazzo resta una bozza (§5.2).
	 *
	 * Errori, in quest'ordine:
	 * - CARD_NOT_OWNED (V6, §5.2): una carta che il giocatore non possiede, o la stessa carta
	 *   indicata più volte delle copie possedute;
	 * - INVALID_SLOT: una carta nella chiave del tipo sbagliato, cioè un Ascendente in una
	 *   chiave pianeta o una creatura nella chiave ASCENDANT.
	 */
	private ResolvedSlots resolveSlots(Player player, Map<DeckSlot, Long> slots) {
		// Copie possedute per carta del catalogo, dalla più vecchia (id più basso)
		Map<Long, List<PlayerCard>> ownedByDefinition = playerCardRepo.findByPlayerId(player.getId()).stream()
				.sorted(Comparator.comparing(PlayerCard::getId))
				.collect(Collectors.groupingBy(pc -> pc.getCardDefinition().getId()));
		// Quante copie di ogni carta sono già state usate in questa richiesta
		Map<Long, Integer> used = new HashMap<>();

		List<String> notOwned = new ArrayList<>();
		List<String> invalidSlots = new ArrayList<>();
		PlayerCard ascendant = null;
		Set<PlayerCard> cards = new HashSet<>();

		for (Map.Entry<DeckSlot, Long> entry : slots.entrySet()) {
			DeckSlot slot = entry.getKey();
			Long definitionId = entry.getValue();
			if (slot == null || definitionId == null) {
				continue; // slot vuoto: ammesso, il mazzo resta una bozza
			}

			List<PlayerCard> copies = ownedByDefinition.getOrDefault(definitionId, List.of());
			int index = used.merge(definitionId, 1, Integer::sum) - 1;
			if (index >= copies.size()) {
				notOwned.add("slot " + slot + ", carta " + definitionId);
				continue;
			}

			PlayerCard copy = copies.get(index);
			CardDefinition definition = copy.getCardDefinition();
			if (slot == DeckSlot.ASCENDANT) {
				if (definition.getType() == CardType.ASCENDANT) {
					ascendant = copy;
				} else {
					invalidSlots.add("slot " + slot + ", carta " + definitionId + ": non è un Ascendente");
				}
			} else if (isCreature(definition)) {
				cards.add(copy);
			} else {
				invalidSlots.add("slot " + slot + ", carta " + definitionId + ": non è una creatura");
			}
		}

		if (!notOwned.isEmpty()) {
			throw new RuleViolationException(ApiErrorCode.CARD_NOT_OWNED, notOwned);
		}
		if (!invalidSlots.isEmpty()) {
			throw new RuleViolationException(ApiErrorCode.INVALID_SLOT, invalidSlots);
		}
		return new ResolvedSlots(ascendant, cards);
	}

	/** Creatura con pianeta: l'unico tipo di carta che ha uno slot. */
	private boolean isCreature(CardDefinition card) {
		return card.getType() == CardType.CREATURE && card.getPlanet() != null;
	}

	/** Slot di una creatura: il nome del pianeta in maiuscolo ("Sole" -> SOLE). */
	private DeckSlot slotOf(CardDefinition card) {
		return DeckSlot.valueOf(card.getPlanet().getName().toUpperCase(Locale.ROOT));
	}

	private void apply(Deck deck, DeckSaveRequest request, ResolvedSlots resolved) {
		deck.setName(request.name().trim());
		deck.setAscendant(resolved.ascendant());
		deck.getPlayerCards().clear();
		deck.getPlayerCards().addAll(resolved.cards());
		// Impostato anche qui: rende il mazzo "sporco" anche quando cambiano solo le carte,
		// così Hibernate aumenta version e scrive l'UPDATE
		deck.setUpdatedAt(Instant.now());
	}

	// ------------------------------------------------------------ risposte

	private DeckResponse toResponse(Deck deck) {
		Validation validation = validate(deck);
		return new DeckResponse(
				deck.getId(),
				deck.getName(),
				deck.getUpdatedAt(),
				slotsOf(deck),
				validation.valid(),
				validation.problems(),
				validation.elementBalance(),
				effectiveStatsOf(deck));
	}

	/** Anche la lista chiede l'esito all'engine: una chiamata per mazzo (al massimo MAX_DECKS). */
	private DeckSummary toSummary(Deck deck) {
		Validation validation = validate(deck);
		return new DeckSummary(deck.getId(), deck.getName(), validation.valid(),
				validation.problems().size(), deck.getUpdatedAt());
	}

	/**
	 * Sempre 8 chiavi, nell'ordine del regolamento; null = slot vuoto.
	 * Ogni creatura va nello slot del suo pianeta. Lo slot ha posto per una sola carta:
	 * se ci sono più creature dello stesso pianeta, o carte che non sono creature, quelle
	 * in più non compaiono qui. Restano salvate e le segnalano i problemi (V4, V7).
	 */
	private Map<DeckSlot, Long> slotsOf(Deck deck) {
		Map<DeckSlot, Long> slots = new EnumMap<>(DeckSlot.class);
		for (DeckSlot slot : DeckSlot.values()) {
			slots.put(slot, null);
		}
		if (deck.getAscendant() != null) {
			slots.put(DeckSlot.ASCENDANT, deck.getAscendant().getCardDefinition().getId());
		}
		deck.getPlayerCards().stream()
				.map(PlayerCard::getCardDefinition)
				.filter(this::isCreature)
				.sorted(Comparator.comparing(CardDefinition::getId)) // risposta sempre uguale
				.forEach(card -> slots.putIfAbsent(slotOf(card), card.getId()));
		return slots;
	}

	/**
	 * Bonus fissi di ogni creatura in questo Cielo (§5.1), per id della carta del catalogo.
	 * Senza i bonus che dipendono dalla partita (vantaggio di elemento, tiro dell'Aria).
	 */
	private Map<Long, EffectiveStats> effectiveStatsOf(Deck deck) {
		List<CardDefinition> creatures = creaturesOf(deck);
		if (creatures.isEmpty()) {
			return Map.of();
		}
		CardDefinition ascendant = deck.getAscendant() == null ? null : deck.getAscendant().getCardDefinition();
		List<EffectiveStats> stats = stats(deck.getPlayer().getGod(), ascendant, creatures);
		Map<Long, EffectiveStats> byCard = new LinkedHashMap<>();
		for (int i = 0; i < creatures.size(); i++) {
			byCard.putIfAbsent(creatures.get(i).getId(), stats.get(i));
		}
		return byCard;
	}
}
