package com.l9_anagrams.entity;

import java.time.Instant;

import com.l9_anagrams.enums.CreditReason;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Registro dei crediti guadagnati.
 *
 * <p>
 * I vincoli unique impediscono i premi doppi: una sola riga per giocatore e partita, una sola per
 * giocatore e missione completata, una sola per il mazzo natale. Il saldo si aggiorna con
 * {@code PlayerRepo.addCredits} nella stessa transazione.
 */
@Entity
@Table(name = "credit_transaction", uniqueConstraints = {
		@UniqueConstraint(name = "uk_credit_tx_player_match", columnNames = { "player_id", "match_id" }),
		@UniqueConstraint(name = "uk_credit_tx_player_mission", columnNames = { "player_id", "mission_progress_id" }),
		@UniqueConstraint(name = "uk_credit_tx_player_natal_chart", columnNames = { "player_id", "natal_chart_id" })
})
@Getter
@Setter
public class CreditTransaction {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "player_id", nullable = false)
	private Player player;

	@Column(nullable = false)
	private long amount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private CreditReason reason;

	/** La sfida premiata; {@code null} se non è una sfida. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "match_id")
	private Match match;

	/** La missione completata; {@code null} se non è una missione. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "mission_progress_id")
	private PlayerMissionProgress missionProgress;

	/** Il mazzo natale completato; {@code null} se non è il mazzo natale. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "natal_chart_id")
	private NatalChart natalChart;

	@Column(nullable = false)
	private Instant createdAt;

	public static CreditTransaction forChallenge(Player player, Match match, long amount, Instant now) {
		CreditTransaction transaction = new CreditTransaction();
		transaction.setPlayer(player);
		transaction.setMatch(match);
		transaction.setAmount(amount);
		transaction.setReason(CreditReason.CHALLENGE);
		transaction.setCreatedAt(now);
		return transaction;
	}

	public static CreditTransaction forMission(Player player, PlayerMissionProgress progress, long amount, Instant now) {
		CreditTransaction transaction = new CreditTransaction();
		transaction.setPlayer(player);
		transaction.setMissionProgress(progress);
		transaction.setAmount(amount);
		transaction.setReason(CreditReason.MISSION);
		transaction.setCreatedAt(now);
		return transaction;
	}

	public static CreditTransaction forNatalDeck(Player player, NatalChart chart, long amount, Instant now) {
		CreditTransaction transaction = new CreditTransaction();
		transaction.setPlayer(player);
		transaction.setNatalChart(chart);
		transaction.setAmount(amount);
		transaction.setReason(CreditReason.NATAL_DECK);
		transaction.setCreatedAt(now);
		return transaction;
	}
}
