package com.l9_anagrams.entity;

import java.time.LocalDateTime;

import com.l9_anagrams.enums.NotificationType;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Notifica salvata per un giocatore (contratto §13): resta anche se al momento dell'evento
 * il giocatore non era collegato allo stream SSE.
 *
 * <p>
 * I riferimenti (sfida, partita, scambio, amicizia) sono solo id, senza chiave esterna:
 * una richiesta d'amicizia rifiutata viene cancellata, la notifica resta valida.
 */
@Entity
@Table(name = "notification", indexes = {
		@Index(name = "idx_notification_recipient", columnList = "recipient_id, id"),
		@Index(name = "idx_notification_created", columnList = "created_at") })
@Getter
@Setter
public class Notification {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recipient_id", nullable = false)
	private Player recipient;

	/** Il giocatore che ha causato l'evento; {@code null} per gli eventi di sistema. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "actor_id")
	private Player actor;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private NotificationType type;

	private Long challengeId;

	private Long matchId;

	private Long tradeId;

	private Long friendshipId;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	/** {@code null} se non è ancora stata letta. */
	private LocalDateTime readAt;
}
