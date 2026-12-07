import { ElementEmblem } from '@/components/game/ElementEmblem'
import { GoldClasp } from '@/components/ornaments/GoldClasp'
import { TilePanel } from '@/components/panels/TilePanel'
import { Icon } from '@/components/ui/Icon'
import type { PlanetCode } from '@/domain/game'
import { PLANET_GLYPHS, PLANET_LABELS, SIGN_GLYPHS, TIER_LABELS } from '@/domain/labels'
import { PLANET_TIER } from '@/domain/rules'
import type { CardDefinition } from '@/features/cards/types'
import { StatPills } from '@/features/decks/components/StatPills'
import { SKY_COPY } from '@/features/decks/messages'
import type { DeckSlot } from '@/features/decks/types'

const COPY = SKY_COPY.slot

/** Filo della miniatura nel colore della rarità (tavola: bordo interno di 1 px). */
const TIER_RING = {
  COMMON: 'inset-ring-tier-comune-text/70',
  RARE: 'inset-ring-tier-rara-text/70',
  EPIC: 'inset-ring-tier-epica-text/70',
  LEGENDARY: 'inset-ring-tier-leggendaria-text/70',
  ASCENDANT: 'inset-ring-tier-ascendente-text/70',
} as const

/** Colore della rarità nel sopratitolo (token dei tier, versione testo). */
const TIER_TEXT = {
  COMMON: 'text-tier-comune-text',
  RARE: 'text-tier-rara-text',
  EPIC: 'text-tier-epica-text',
  LEGENDARY: 'text-tier-leggendaria-text',
  ASCENDANT: 'text-tier-ascendente-text',
} as const

/** Proprietà di {@link SkySlotTile}. */
export interface SkySlotTileProps {
  slot: DeckSlot
  card: CardDefinition | null
  /** Casella aperta nel selettore. */
  selected: boolean
  /** Per l'Ascendente: le carte del Cielo con il suo segno (ricevono +1 ATK, come nell'engine). */
  ascendantTargets?: string[]
  /**
   * Per una creatura: i bonus che riceve nel Cielo oltre ai valori stampati (dall'engine), oppure
   * `afterSave` se la carta o l'Ascendente sono cambiati e si sapranno dopo il salvataggio.
   */
  bonus?: { atk: number; def: number } | 'afterSave'
  onSelect: () => void
}

/**
 * Una casella del Cielo (S07, tavola Collezione-Cielo): pianeta e rarità, la carta con segno,
 * ATK e DEF stampati e casa; per l'Ascendente, a quali carte dà il bonus. Vuota: "Scegli il
 * segno". Toccandola si apre il selettore di quella casella.
 */
export function SkySlotTile({
  slot,
  card,
  selected,
  ascendantTargets = [],
  bonus,
  onSelect,
}: SkySlotTileProps) {
  const isAscendant = slot === 'ASCENDANT'
  const tier = isAscendant ? 'ASCENDANT' : PLANET_TIER[slot as PlanetCode]
  const eyebrow = isAscendant
    ? COPY.ascendant
    : `${PLANET_LABELS[slot as PlanetCode]} · ${TIER_LABELS[tier]}`

  return (
    // La casella aperta nel selettore: fermaglio d'oro sul bordo (come la voce attiva della barra),
    // bagliore e la freccia verso il selettore a destra; le altre si accendono al passaggio
    <div className="relative h-full">
      {selected && (
        <GoldClasp size={20} className="absolute -top-2.5 left-1/2 z-10 -translate-x-1/2" />
      )}
      <TilePanel
        as="div"
        className={`h-full ${selected ? 'tile-panel--glow' : 'tile-panel--hover'}`}
      >
        <button
          type="button"
          aria-pressed={selected}
          onClick={onSelect}
          className="flex h-full w-full cursor-pointer items-center gap-3 border-0 bg-transparent py-2.5 pr-4 pl-4 text-left sm:py-3 sm:pr-5 sm:pl-5"
        >
          {/* Miniatura: l'illustrazione ritagliata dalla carta (tavola: 56 × 76), non la carta
            intera rimpicciolita, che a questa misura diventa illeggibile. */}
          <span
            aria-hidden="true"
            className={`relative flex h-[4rem] w-12 shrink-0 items-center justify-center overflow-hidden rounded-[4px] bg-bg-deep/70 inset-ring sm:h-[4.75rem] sm:w-14 ${
              card ? TIER_RING[tier] : 'inset-ring-gold/35'
            }`}
          >
            {card?.imageUrl ? (
              <img
                src={card.imageUrl}
                alt=""
                className="absolute top-[-52%] left-[-56%] w-[212%] max-w-none"
              />
            ) : (
              <Icon
                name={isAscendant ? 'ascendente' : 'carta'}
                size={24}
                className="text-gold/60"
              />
            )}
          </span>
          <span className="flex min-w-0 flex-1 flex-col gap-1">
            <span className="flex items-center gap-2">
              <span
                className={`flex items-center gap-1.5 type-eyebrow tracking-[0.12em] uppercase ${TIER_TEXT[tier]}`}
              >
                {!isAscendant && (
                  <span aria-hidden="true" className="font-symbol text-[0.875rem] font-normal">
                    {PLANET_GLYPHS[slot as PlanetCode]}
                  </span>
                )}
                {eyebrow}
              </span>
            </span>
            <span className="truncate font-display text-[0.9375rem] font-bold text-text">
              {card ? (
                <>
                  {card.name}{' '}
                  <span aria-hidden="true" className="font-symbol font-normal text-gold-bright">
                    {SIGN_GLYPHS[card.sign]}
                  </span>
                </>
              ) : isAscendant ? (
                COPY.chooseAscendant
              ) : (
                COPY.choose
              )}
            </span>
            {card && !isAscendant && (
              <span className="flex flex-wrap items-center gap-2">
                <StatPills card={card} />
                {card.house && <span className="text-text-muted type-meta">Casa {card.house}</span>}
                {bonus === 'afterSave' ? (
                  <span className="text-text-muted type-meta">{COPY.afterSave}</span>
                ) : (
                  bonus &&
                  (bonus.atk > 0 || bonus.def > 0) && (
                    <span className="text-gold-bright type-meta-strong">
                      {COPY.bonus(bonus.atk, bonus.def)}
                    </span>
                  )
                )}
              </span>
            )}
            {card && isAscendant && (
              <span className="text-text-muted type-meta">
                {COPY.ascendantTargets(ascendantTargets)}
              </span>
            )}
          </span>
          {/* Colonna destra fissa: l'elemento in alto, la freccia della casella aperta (o il "+"
              di quella vuota) al centro. Niente si sposta quando la casella si apre. */}
          <span
            aria-hidden="true"
            className="flex w-5 shrink-0 flex-col items-center self-stretch text-gold-bright"
          >
            <span className="flex h-5 items-center">
              {card && !isAscendant && <ElementEmblem element={card.element} size={16} />}
            </span>
            <span className="flex flex-1 items-center">
              {selected && <Icon name="avanti" size={20} className="hidden xl:block" />}
              {!card && <Icon name="aggiungi" size={20} className={selected ? 'xl:hidden' : ''} />}
            </span>
            <span className="h-5" />
          </span>
        </button>
      </TilePanel>
    </div>
  )
}
