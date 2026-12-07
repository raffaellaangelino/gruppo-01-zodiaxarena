package com.l9_anagrams.entity;

import java.time.LocalDateTime;

import com.l9_anagrams.enums.ChallengeCancelReason;
import com.l9_anagrams.enums.ChallengeStatus;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Una sfida tra due giocatori, dalla proposta alla partita giocata.
 *
 * <p>
 * Lo sfidante gioca con la copia del mazzo fatta alla creazione. {@code challengedReadAt} e
 * {@code challengerReadAt} dicono se ciascuno ha già visto il Rotolo: {@code null} vuol dire non visto.
 */
@Entity
@Table(name = "challenge")
@Getter
@Setter
public class Challenge {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "challenger_id", nullable = false)
	private Player challenger;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "challenged_id", nullable = false)
	private Player challenged;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ChallengeStatus status;

	// La copia del mazzo nasce insieme alla sfida: si salva con lei (come in Match)
	@ManyToOne(fetch = FetchType.LAZY, optional = false, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
	@JoinColumn(name = "challenger_deck_snapshot_id", nullable = false)
	private ChallengeDeckSnapshot challengerDeckSnapshot;

	@Column(nullable = false)
	private LocalDateTime createdAt;

	@Column(nullable = false)
	private LocalDateTime updatedAt;

	/** {@code null} solo per le righe create prima delle scadenze: il job la completa all'avvio. */
	private LocalDateTime expiresAt;
	private LocalDateTime challengedReadAt;
	private LocalDateTime challengerReadAt;

	@OneToOne(mappedBy = "challenge")
	private Match match;

	@Enumerated(EnumType.STRING)
	private ChallengeCancelReason cancelReason;
}
