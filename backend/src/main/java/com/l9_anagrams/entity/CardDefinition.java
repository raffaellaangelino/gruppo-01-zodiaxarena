package com.l9_anagrams.entity;

import com.l9_anagrams.enums.CardType;
import com.l9_anagrams.enums.House;

import java.util.Locale;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "card_definition")
@Getter
@Setter
public class CardDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Codice stabile della carta (contratto §1.3): {@code PIANETA-SEGNO-CASA} per le creature
     * ({@code SOLE-LEONE-I}), {@code ASCENDENTE-SEGNO} per gli Ascendenti.
     *
     * <p>
     * Si ricava dall'identità della carta, quindi è uguale in tutti gli ambienti. NOT NULL e UNIQUE li
     * applica {@code data.sql}: con {@code ddl-auto=update} Hibernate non riesce ad aggiungere una colonna
     * NOT NULL a una tabella piena.
     */
    @Column(length = 40)
    private String code;

    /** Numero editoriale stampato sulla carta: {@code 005} per le creature, {@code ASC-05} per gli Ascendenti. */
    @Column(length = 10)
    private String number;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CardType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "house")
    private House house;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sign_id", nullable = false)
    private Sign sign;

    // **Null se type = ASCENDANT. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "planet_id")
    private Planet planet;

    private String imgId;

    @Column(nullable = false)
    private boolean active = true;

    public CardDefinition() {

    }

    // CREATURA: ha sempre un pianeta
    public CardDefinition(Sign sign, Planet planet, String imgId) {
        this.type = CardType.CREATURE;
        this.house = House.I;
        this.sign = sign;
        this.planet = planet;
        this.imgId = imgId;
        this.active = true;
        this.code = codeOf(CardType.CREATURE, House.I, sign, planet);
    }

    // Ascendente: nessun pianeta
    public CardDefinition(Sign sign, String imgId) {
        this.type = CardType.ASCENDANT;
        this.house = null;
        this.sign = sign;
        this.planet = null;
        this.imgId = imgId;
        this.code = codeOf(CardType.ASCENDANT, null, sign, null);
    }

    /**
     * Codice stabile di una carta: {@code SOLE-LEONE-I} per una creatura, {@code ASCENDENTE-LEONE} per un Ascendente.
     *
     * <p>
     * Stessa regola del backfill in {@code data.sql}.
     */
    public static String codeOf(CardType type, House house, Sign sign, Planet planet) {
        String signName = sign.getName().trim().toUpperCase(Locale.ROOT);
        if (type == CardType.ASCENDANT) {
            return "ASCENDENTE-" + signName;
        }
        return planet.getName().trim().toUpperCase(Locale.ROOT) + "-" + signName + "-" + house.name();
    }
}
