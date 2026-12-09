package com.l9_anagrams.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.dto.faction.FactionDto;
import com.l9_anagrams.dto.faction.FactionInfoDto;
import com.l9_anagrams.dto.faction.PlayerFactionResponseDto;
import com.l9_anagrams.dto.faction.PlayerFactionResponseDto.DeckImpactDto;
import com.l9_anagrams.dto.faction.PlayerFactionResponseDto.FactionWindowDto;
import com.l9_anagrams.entity.Deck;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.entity.PlayerCard;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.enums.OnboardingStep;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ConflictException;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.DeckRepo;
import com.l9_anagrams.repo.PlayerRepo;

/**
 * Fazione del giocatore (contratto §11).
 *
 * <p>
 * La prima scelta (onboarding) è sempre permessa e non conta come cambio; dopo, un solo cambio per
 * ciclo lunare e solo nelle 72 ore che partono dalla luna piena. Il cambio vale per i Cieli e le
 * sfide future: le sfide già create tengono il Dio copiato nel loro {@code ChallengeDeckSnapshot}.
 * Il giocatore si identifica con l'userId del token ({@code Player.id = AppUser.id}).
 */
@Service
public class FactionService {

	private final PlayerRepo playerRepo;
	private final DeckRepo deckRepo;
	private final LunarCalendar lunarCalendar;

	public FactionService(PlayerRepo playerRepo, DeckRepo deckRepo, LunarCalendar lunarCalendar) {
		this.playerRepo = playerRepo;
		this.deckRepo = deckRepo;
		this.lunarCalendar = lunarCalendar;
	}

	/** {@code GET /api/factions}: i Dei della fase attuale (Ade solo dalla fase 2). */
	public List<FactionInfoDto> listFactions() {
		return Arrays.stream(God.values()).map(FactionInfoDto::of).toList();
	}

	/**
	 * Fazione attuale, finestra di cambio e quante creature di ogni Cielo ogni Dio potenzierebbe.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore non esiste
	 */
	@Transactional(readOnly = true)
	public PlayerFactionResponseDto getFaction(Long playerId) {
		Player player = playerRepo.findById(playerId).orElseThrow(FactionService::playerNotFound);
		Instant now = lunarCalendar.now();
		LunarCycle cycle = lunarCalendar.cycleAt(now);
		return new PlayerFactionResponseDto(
				FactionDto.of(player.getGod()),
				window(cycle, now),
				changedInCycle(player, cycle),
				deckImpact(deckRepo.findByPlayerId(playerId)));
	}

	/**
	 * Prima scelta o cambio della Fazione. Scegliere il Dio attuale non consuma il cambio del ciclo.
	 *
	 * @throws ResourceNotFoundException 404 RESOURCE_NOT_FOUND se il giocatore non esiste
	 * @throws ConflictException         409 FACTION_WINDOW_CLOSED se si è fuori dalla finestra della luna piena
	 * @throws ConflictException         409 FACTION_ALREADY_CHANGED se è già stata cambiata in questo ciclo
	 */
	@Transactional
	public PlayerResponseDto chooseFaction(Long playerId, God god) {
		// lock: due richieste dello stesso giocatore non possono cambiare due volte nello stesso ciclo
		Player player = playerRepo.findByForUpdate(playerId).orElseThrow(FactionService::playerNotFound);
		Instant now = lunarCalendar.now();

		if (player.getOnboardingStep() == OnboardingStep.FACTION || player.getGod() == null) {
			player.setGod(god);
			player.setLastGodChange(LocalDateTime.ofInstant(now, ZoneOffset.UTC));
			if (player.getOnboardingStep() == OnboardingStep.FACTION) {
				player.setOnboardingStep(null);
			}
			return PlayerResponseDto.from(player);
		}
		if (player.getGod() == god) {
			// nessun cambio: non consuma il cambio del ciclo
			return PlayerResponseDto.from(player);
		}

		LunarCycle cycle = lunarCalendar.cycleAt(now);
		if (!cycle.isFactionWindowOpen(now)) {
			throw new ConflictException(ApiErrorCode.FACTION_WINDOW_CLOSED,
					"La Fazione si può cambiare solo nei 3 giorni dalla luna piena");
		}
		if (changedInCycle(player, cycle)) {
			throw new ConflictException(ApiErrorCode.FACTION_ALREADY_CHANGED,
					"Fazione già cambiata in questo ciclo lunare");
		}
		player.setGod(god);
		player.setFactionChangedAt(now);
		player.setLastGodChange(LocalDateTime.ofInstant(now, ZoneOffset.UTC));
		return PlayerResponseDto.from(player);
	}

	/** Finestra in corso se aperta, altrimenti la prossima (alla luna piena che chiude il ciclo). */
	static FactionWindowDto window(LunarCycle cycle, Instant now) {
		if (cycle.isFactionWindowOpen(now)) {
			return new FactionWindowDto(true, cycle.start(), cycle.factionWindowEnd());
		}
		return new FactionWindowDto(false, cycle.end(), cycle.end().plus(LunarCycle.FACTION_WINDOW));
	}

	private static boolean changedInCycle(Player player, LunarCycle cycle) {
		return player.getFactionChangedAt() != null && cycle.contains(player.getFactionChangedAt());
	}

	/** Per ogni Cielo, in ordine di id, quante creature riceverebbero il bonus di ciascun Dio (stesso elemento). */
	static List<DeckImpactDto> deckImpact(List<Deck> decks) {
		return decks.stream()
				.sorted(Comparator.comparing(Deck::getId))
				.map(deck -> new DeckImpactDto(deck.getId(), deck.getName(), creaturesByGod(deck)))
				.toList();
	}

	private static Map<God, Integer> creaturesByGod(Deck deck) {
		Map<God, Integer> counts = new EnumMap<>(God.class);
		for (God god : God.values()) {
			int count = 0;
			for (PlayerCard card : deck.getPlayerCards()) {
				if (card.getCardDefinition().getSign().getType() == god.element()) {
					count++;
				}
			}
			counts.put(god, count);
		}
		return counts;
	}

	private static ResourceNotFoundException playerNotFound() {
		return new ResourceNotFoundException("Giocatore non trovato per l'utente corrente");
	}
}
