package com.l9_anagrams.entity;

import java.time.LocalDateTime;

import com.l9_anagrams.enums.FriendshipStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * Amicizia o richiesta d'amicizia tra due giocatori.
 *
 * <p>
 * Una sola riga per coppia: l'id più basso va in {@code playerLow}, quello più alto in {@code playerHigh},
 * e il vincolo unico impedisce due righe, in qualunque direzione. {@code requester} dice chi l'ha chiesta.
 */
@Entity
@Table(name = "friendship", uniqueConstraints = @UniqueConstraint(
        name = "uk_friendship_player_pair",
        columnNames = { "player_low_id", "player_high_id" }))
@Getter
@Setter
public class Friendship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_low_id", nullable = false)
    private Player playerLow;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_high_id", nullable = false)
    private Player playerHigh;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private Player requester;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FriendshipStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime acceptedAt;

    public Friendship() {
    }
}
