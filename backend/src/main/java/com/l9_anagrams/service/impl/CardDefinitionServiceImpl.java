package com.l9_anagrams.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.CardDefinitionResponseDto;
import com.l9_anagrams.dto.CardDetailDto;
import com.l9_anagrams.dto.deck.DeckResponse.EffectiveStats;
import com.l9_anagrams.dto.deck.DeckResponse.StatContribution;
import com.l9_anagrams.dto.deck.DeckResponse.StatSource;
import com.l9_anagrams.entity.CardDefinition;
import com.l9_anagrams.entity.PackDefinition;
import com.l9_anagrams.entity.PackStarOdds;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.enums.CardRarity;
import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CardDefinitionRepo;
import com.l9_anagrams.repo.PackDefinitionRepo;
import com.l9_anagrams.repo.PlayerRepo;
import com.l9_anagrams.service.CardDefinitionService;
import com.l9_anagrams.service.PlayerCardService;

/** Implementa {@link CardDefinitionService}. */
@Service
public class CardDefinitionServiceImpl implements CardDefinitionService {

	private final CardDefinitionRepo repo;
	private final PlayerRepo playerRepo;
	private final PlayerCardService playerCardService;
	private final PackDefinitionRepo packDefinitionRepo;

	CardDefinitionServiceImpl(CardDefinitionRepo repo, PlayerRepo playerRepo, PlayerCardService playerCardService,
			PackDefinitionRepo packDefinitionRepo) {
		this.repo = repo;
		this.playerRepo = playerRepo;
		this.playerCardService = playerCardService;
		this.packDefinitionRepo = packDefinitionRepo;
	}

	@Override
	@Transactional(readOnly = true)
	public List<CardDefinitionResponseDto> getAll() {
		return repo.findByActiveTrue().stream().map(CardDefinitionResponseDto::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public CardDetailDto getDetail(Long appUserId, Long cardId) {
		Player player = playerRepo.findByAppUserId(appUserId)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato per l'utente corrente"));
		CardDefinition card = repo.findById(cardId)
				.orElseThrow(() -> new ResourceNotFoundException("Carta non trovata"));

		SignType element = card.getSign().getType();
		return new CardDetailDto(
				CardDefinitionResponseDto.from(card),
				printedStats(card),
				new CardDetailDto.Element(element.beats(), element.beatenBy(), element.abilityCode()),
				playerCardService.ownership(player.getId(), card),
				howToObtain(card));
	}

	/**
	 * I valori stampati: base del segno e bonus del pianeta.
	 *
	 * <p>
	 * I segni d'Aria non hanno una base fissa (si tira in partita): {@code AIR_ROLL} senza valore,
	 * come nelle statistiche del Cielo.
	 *
	 * @return {@code null} per gli Ascendenti, che non hanno valori
	 */
	private static EffectiveStats printedStats(CardDefinition card) {
		if (card.getType() == CardType.ASCENDANT || card.getPlanet() == null) {
			return null;
		}
		List<StatContribution> atk = new ArrayList<>();
		List<StatContribution> def = new ArrayList<>();
		if (card.getSign().getType() == SignType.AIR) {
			atk.add(new StatContribution(StatSource.AIR_ROLL, null));
			def.add(new StatContribution(StatSource.AIR_ROLL, null));
		} else {
			atk.add(new StatContribution(StatSource.SIGN_BASE, card.getSign().getAtk()));
			def.add(new StatContribution(StatSource.SIGN_BASE, card.getSign().getDef()));
		}
		atk.add(new StatContribution(StatSource.PLANET, card.getPlanet().getAtk()));
		def.add(new StatContribution(StatSource.PLANET, card.getPlanet().getDef()));
		return new EffectiveStats(atk, def);
	}

	/**
	 * Pacchetti in vendita che possono far uscire la rarità della carta (slot fissi e Stella).
	 *
	 * <p>
	 * Usa le stesse regole del backoffice. {@code starOdds} è la probabilità più alta che una Stella
	 * sia di quella rarità, {@code null} se nessun pacchetto ha una Stella che la può dare.
	 */
	private CardDetailDto.HowToObtain howToObtain(CardDefinition card) {
		if (!card.isActive()) {
			return new CardDetailDto.HowToObtain(List.of(), null);
		}
		CardRarity rarity = CardRarity.of(card);
		List<String> packs = new ArrayList<>();
		BigDecimal bestStarOdds = null;
		for (PackDefinition pack : packDefinitionRepo.findByActiveTrueOrderBySortOrderAsc()) {
			if (!BackofficePackServiceImpl.reachableRarities(pack).contains(rarity)) {
				continue;
			}
			packs.add(pack.getCode());
			boolean hasStar = pack.getSlots().stream().anyMatch(slot -> slot.getSlotType().isStar());
			if (!hasStar) {
				continue;
			}
			for (PackStarOdds odds : pack.getStarOdds()) {
				if (odds.getRarity() == rarity && odds.getProbability().signum() > 0
						&& (bestStarOdds == null || odds.getProbability().compareTo(bestStarOdds) > 0)) {
					bestStarOdds = odds.getProbability();
				}
			}
		}
		return new CardDetailDto.HowToObtain(packs, bestStarOdds == null ? null : bestStarOdds.doubleValue());
	}
}
