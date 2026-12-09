package com.l9_anagrams.service;

import java.time.Instant;
import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.l9_anagrams.config.RewardsProperties;
import com.l9_anagrams.entity.CreditTransaction;
import com.l9_anagrams.entity.Match;
import com.l9_anagrams.entity.Player;
import com.l9_anagrams.exception.ResourceNotFoundException;
import com.l9_anagrams.repo.CreditTransactionRepo;
import com.l9_anagrams.repo.PlayerRepo;

import tools.jackson.databind.JsonNode;

/**
 * Crediti di fine sfida (regolamento, "Come si guadagnano i crediti") e avanzamento delle missioni.
 *
 * <p>
 * Per ciascuno dei due giocatori, separatamente: vince → win, perde o pareggia → played,
 * ma solo se oggi (zona configurata) ha meno di dailyLimit sfide premiate e meno di
 * perOpponentDailyLimit sfide premiate contro lo stesso avversario (chiunque l'abbia lanciata).
 * La stessa partita può quindi essere premiata per uno e non per l'altro.
 * Le missioni sulle partite contano solo le sfide premiate per quel giocatore (anti-farming).
 */
@Service
public class ChallengeRewardService {
	private final PlayerRepo playerRepo;
	private final CreditTransactionRepo creditRepo;
	private final MissionService missionService;
	private final RewardPeriods periods;
	private final RewardsProperties properties;

	public ChallengeRewardService(
			PlayerRepo playerRepo,
			CreditTransactionRepo creditRepo,
			MissionService missionService,
			RewardPeriods periods,
			RewardsProperties properties) {
		this.playerRepo = playerRepo;
		this.creditRepo = creditRepo;
		this.missionService = missionService;
		this.periods = periods;
		this.properties = properties;
	}

	/**
	 * Premia i due giocatori di una sfida appena giocata.
	 *
	 * <p>
	 * Va chiamato nella transazione di {@link ChallengeService#accept}, dopo l'esito dell'engine:
	 * se la transazione viene annullata, nessuno riceve crediti né progressi.
	 *
	 * @param result {@code GameResult} dell'engine, lo stesso salvato in {@code Match.enginePayload}
	 */
	@Transactional
	public void rewardMatch(Match match, JsonNode result) {
		Long challengerId = match.getChallenger().getId();
		Long challengedId = match.getChallenged().getId();

		// Lock prima di contare, in ordine di id crescente (come ChallengeService.create)
		Player first = lock(Math.min(challengerId, challengedId));
		Player second = lock(Math.max(challengerId, challengedId));
		Player challenger = first.getId().equals(challengerId) ? first : second;
		Player challenged = first.getId().equals(challengerId) ? second : first;

		// Tutto quello che serve dalla partita si legge ora: addCredits svuota il persistence context
		MatchFacts challengerFacts = MatchFacts.forChallenger(match, result);
		MatchFacts challengedFacts = MatchFacts.forChallenged(match, result);

		long challengerCredits = reward(challenger, match, challengerFacts);
		long challengedCredits = reward(challenged, match, challengedFacts);

		if (challengerCredits > 0) {
			playerRepo.addCredits(challengerId, challengerCredits);
		}
		if (challengedCredits > 0) {
			playerRepo.addCredits(challengedId, challengedCredits);
		}
	}

	/** @return crediti da accreditare al giocatore (sfida + missioni completate); 0 se non premiata */
	private long reward(Player player, Match match, MatchFacts facts) {
		if (!isRewardable(facts)) {
			return 0;
		}
		Instant now = periods.now();
		long amount = facts.won() ? properties.challenge().win() : properties.challenge().played();
		creditRepo.save(CreditTransaction.forChallenge(player, match, amount, now));
		return amount + missionService.advanceForMatch(player, match, facts);
	}

	/** Sotto i due limiti giornalieri: sfide premiate in tutto e contro lo stesso avversario. */
	private boolean isRewardable(MatchFacts facts) {
		LocalDate today = periods.today();
		Instant from = periods.startOf(today);
		Instant to = periods.startOf(today.plusDays(1));
		RewardsProperties.Challenge limits = properties.challenge();
		return creditRepo.countRewardedChallenges(facts.playerId(), from, to) < limits.dailyLimit()
				&& creditRepo.countRewardedAgainst(facts.playerId(), facts.opponentId(), from, to)
						< limits.perOpponentDailyLimit();
	}

	private Player lock(Long playerId) {
		return playerRepo.findByForUpdate(playerId)
				.orElseThrow(() -> new ResourceNotFoundException("Giocatore non trovato"));
	}
}
