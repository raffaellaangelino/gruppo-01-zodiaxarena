package com.l9_anagrams.entity;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * L'Ascendente della stagione ricevuto completando la missione speciale settimanale.
 *
 * <p>
 * Il vincolo unique garantisce al massimo un Ascendente per giocatore e stagione zodiacale.
 */
@Entity
@Table(name = "season_ascendant_grant", uniqueConstraints = @UniqueConstraint(
		name = "uk_season_ascendant_player_season", columnNames = { "player_id", "season_start" }))
@Getter
@Setter
public class SeasonAscendantGrant {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "player_id", nullable = false)
	private Player player;

	/** Primo giorno della stagione zodiacale (es. 2026-11-22 per il Sagittario). */
	@Column(name = "season_start", nullable = false)
	private LocalDate seasonStart;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "card_definition_id", nullable = false)
	private CardDefinition cardDefinition;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "player_card_id", nullable = false)
	private PlayerCard playerCard;

	/** La partita che ha completato la missione speciale. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "match_id")
	private Match match;

	@Column(nullable = false)
	private Instant grantedAt;
}
