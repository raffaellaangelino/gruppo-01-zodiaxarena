package com.l9_anagrams.entity;

/**
 * Elemento di un segno.
 *
 * Vantaggi e abilità servono a descrivere la carta (GET /api/cards/{id}/detail, §4.3): in partita
 * li applica l'engine (Element.beats, RuleAbilities), che resta la fonte delle regole. Se l'engine
 * cambia un vantaggio o un'abilità, va cambiato anche qui.
 */
public enum SignType {
    FIRE,
    EARTH,
    AIR,
    WATER;

    /** L'elemento che questo batte: Acqua > Fuoco > Terra > Aria > Acqua. */
    public SignType beats() {
        return switch (this) {
            case WATER -> FIRE;
            case FIRE -> EARTH;
            case EARTH -> AIR;
            case AIR -> WATER;
        };
    }

    /** L'elemento che batte questo. */
    public SignType beatenBy() {
        for (SignType other : values()) {
            if (other.beats() == this) {
                return other;
            }
        }
        throw new IllegalStateException("No element beats " + this);
    }

    /**
     * Codice dell'abilità dell'elemento, che il frontend traduce:
     * FIRE_ATK_1 (+1 ATK in attacco), WATER_DEF_1 (+1 DEF all'ingresso),
     * EARTH_PV_DAMAGE_MINUS_1 (-1 danno ai PV quando la carta cade),
     * AIR_RANDOM_STATS (ATK e DEF tirati con 2d4 × 2 all'ingresso).
     */
    public String abilityCode() {
        return switch (this) {
            case FIRE -> "FIRE_ATK_1";
            case WATER -> "WATER_DEF_1";
            case EARTH -> "EARTH_PV_DAMAGE_MINUS_1";
            case AIR -> "AIR_RANDOM_STATS";
        };
    }
}
