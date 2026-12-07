package com.l9_anagrams.entity;

import java.time.LocalDate;

import com.l9_anagrams.enums.MissionPeriod;
import com.l9_anagrams.enums.MissionType;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Una missione (giornaliera, settimanale, speciale, mensile), caricata da {@code data.sql} o creata dal backoffice.
 *
 * <p>
 * Obiettivo, ricompensa, tipo e parametri non si modificano: si disattiva e se ne crea una nuova,
 * perché {@code PlayerMissionProgress} punta all'id. Per lo stesso motivo non si cancella.
 */
@Entity
@Table(name = "mission_definition")
@Getter
@Setter
public class MissionDefinition {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 64)
	private String code;

	@Column(nullable = false)
	private String title;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private MissionPeriod period;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private MissionType type;

	/** Solo {@code WIN_WITHIN_ROUNDS}. */
	@Column(name = "max_rounds")
	private Integer maxRounds;

	/** Solo {@code WIN_WITH_MARGIN}. */
	@Column(name = "min_pv")
	private Integer minPv;

	/** Solo {@code WIN_WITH_ELEMENT}. */
	@Enumerated(EnumType.STRING)
	@Column(name = "element")
	private SignType element;

	@Column(nullable = false)
	private int target;

	@Column(nullable = false)
	private int reward;

	@Column(nullable = false)
	private boolean active = true;

	/** {@code null} se non c'è un inizio. */
	private LocalDate validFrom;

	/** Ultimo giorno valido, compreso; {@code null} se non c'è una fine. */
	private LocalDate validTo;

	/** Ordine di visualizzazione nel periodo. */
	@Column(name = "sort_order", nullable = false)
	private int sortOrder;

	/** Attiva e valida nel giorno indicato. */
	public boolean isAvailableOn(LocalDate day) {
		return active
				&& (validFrom == null || !day.isBefore(validFrom))
				&& (validTo == null || !day.isAfter(validTo));
	}
}
