package com.l9_anagrams.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Il mazzo natale di un giocatore: le 8 carte obiettivo (7 pianeti e l'Ascendente) calcolate dai dati di nascita.
 *
 * <p>
 * Data e ora di nascita non si salvano: restano solo gli obiettivi, che non si cambiano più. Quando il
 * giocatore possiede insieme tutte le carte riceve i crediti una sola volta ({@code completedAt}).
 */
@Entity
@Table(name = "natal_chart", uniqueConstraints = @UniqueConstraint(
		name = "uk_natal_chart_player", columnNames = "player_id"))
@Getter
@Setter
public class NatalChart {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "player_id", nullable = false)
	private Player player;

	/** {@code true} se il giocatore ha indicato l'ora di nascita (altrimenti la Luna è calcolata a mezzogiorno). */
	@Column(nullable = false)
	private boolean timeKnown;

	@Column(nullable = false)
	private Instant createdAt;

	/** Quando il mazzo è stato completato e premiato; {@code null} finché manca una carta. */
	private Instant completedAt;

	@OneToMany(mappedBy = "natalChart", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<NatalChartTarget> targets = new ArrayList<>();

	public boolean isCompleted() {
		return completedAt != null;
	}

	public void addTarget(Planet planet, Sign sign) {
		NatalChartTarget target = new NatalChartTarget();
		target.setNatalChart(this);
		target.setPlanet(planet);
		target.setSign(sign);
		targets.add(target);
	}
}
