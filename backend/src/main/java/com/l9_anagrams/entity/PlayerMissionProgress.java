package com.l9_anagrams.entity;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Avanzamento di un giocatore in una missione, per periodo.
 *
 * <p>
 * La riga nasce al primo avanzamento (senza riga l'avanzamento è 0); un nuovo periodo vuol dire una
 * nuova riga, senza scheduler.
 */
@Entity
@Table(name = "player_mission_progress", uniqueConstraints = @UniqueConstraint(
		name = "uk_mission_progress_player_mission_period", columnNames = { "player_id", "mission_id", "period_start" }))
@Getter
@Setter
public class PlayerMissionProgress {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "player_id", nullable = false)
	private Player player;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "mission_id", nullable = false)
	private MissionDefinition mission;

	@Column(name = "period_start", nullable = false)
	private LocalDate periodStart;

	@Column(nullable = false)
	private int progress;

	private Instant completedAt;

	/** La partita che ha completato la missione, per i premi del Rotolo; {@code null} se completata altrimenti. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "completed_by_match_id")
	private Match completedByMatch;

	public boolean isCompleted() {
		return completedAt != null;
	}
}
