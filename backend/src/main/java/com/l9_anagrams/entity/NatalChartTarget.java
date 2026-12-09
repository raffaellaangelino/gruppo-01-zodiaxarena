package com.l9_anagrams.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Una carta obiettivo del mazzo natale: un pianeta in un segno, o l'Ascendente di un segno.
 *
 * <p>
 * Vale qualsiasi carta con lo stesso pianeta e segno, di qualunque Casa.
 */
@Entity
@Table(name = "natal_chart_target")
@Getter
@Setter
public class NatalChartTarget {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "natal_chart_id", nullable = false)
	private NatalChart natalChart;

	/** {@code null} per l'Ascendente. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "planet_id")
	private Planet planet;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "sign_id", nullable = false)
	private Sign sign;
}
