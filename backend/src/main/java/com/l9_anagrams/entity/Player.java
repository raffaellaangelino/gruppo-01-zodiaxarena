package com.l9_anagrams.entity;

import java.time.Instant;
import java.time.LocalDateTime;

import org.hibernate.annotations.ColumnDefault;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import com.l9_anagrams.enums.God;
import com.l9_anagrams.enums.OnboardingStep;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Entity
@Table(name = "player")
@Getter
@Setter
public class Player {

    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "id")
    private AppUser appUser;

    @Column(nullable = false, unique = true)
    private String nickName;

    @Column(nullable = false)
    private long credits = 0;

    @Enumerated(EnumType.STRING)
    private God god;

    private LocalDateTime lastGodChange;

    /**
     * Ultimo cambio di Fazione dopo la prima scelta, che non lo valorizza.
     *
     * <p>
     * Al massimo uno per ciclo lunare, nella finestra della luna piena. {@code null} se mai cambiata.
     */
    private Instant factionChangedAt;

    /** Impostazione "Note del Rotolo" (§14). */
    @ColumnDefault("true")
    @Column(nullable = false)
    private boolean replayNotes = true;

    @Column(nullable = false)
    private int pityCounter = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sun_sign_id")
    private Sign sunSign;

    @Enumerated(EnumType.STRING)
    @Column(name = "onboarding_step")
    private OnboardingStep onboardingStep;

    /** Data d'iscrizione ({@code joinedAt} del profilo, contratto §10.3). */
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    /**
     * Vetrina del profilo (§10.3): fino a 6 carte del catalogo (id di {@code CardDefinition}), nell'ordine scelto.
     *
     * <p>
     * In lettura si mostrano solo quelle ancora possedute.
     */
    @ElementCollection
    @CollectionTable(name = "player_showcase", joinColumns = @JoinColumn(name = "player_id"))
    @OrderColumn(name = "position")
    @Column(name = "card_definition_id", nullable = false)
    private List<Long> showcaseCardIds = new ArrayList<>();

    @OneToMany(mappedBy = "player")
    private List<PlayerCard> playerCards = new ArrayList<>();

    @OneToMany(mappedBy = "player")
    private List<Deck> decks = new ArrayList<>();

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Player() {

    }

    public Player(AppUser appUser, String nickName) {
        this.appUser = appUser;
        this.nickName = nickName;
    }
}
