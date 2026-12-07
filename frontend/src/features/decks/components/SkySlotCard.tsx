import { Icon } from '@/components/ui/Icon'
import type { PlanetCode } from '@/domain/game'
import { PLANET_GLYPHS, PLANET_LABELS, SIGN_GLYPHS } from '@/domain/labels'
import { PLANET_TIER } from '@/domain/rules'
import { printedStats } from '@/features/cards/stats'
import type { CardDefinition } from '@/features/cards/types'
import { SKY_COPY } from '@/features/decks/messages'
import type { DeckSlot } from '@/features/decks/types'

const COPY = SKY_COPY.slot

/** Filo nel colore della rarità (come la miniatura della casella intera). */
const TIER_RING = {
  COMMON: 'inset-ring-tier-comune-text/70',
  RARE: 'inset-ring-tier-rara-text/70',
  EPIC: 'inset-ring-tier-epica-text/70',
  LEGENDARY: 'inset-ring-tier-leggendaria-text/70',
  ASCENDANT: 'inset-ring-tier-ascendente-text/70',
} as const

const TIER_TEXT = {
  COMMON: 'text-tier-comune-text',
  RARE: 'text-tier-rara-text',
  EPIC: 'text-tier-epica-text',
  LEGENDARY: 'text-tier-leggendaria-text',
  ASCENDANT: 'text-tier-ascendente-text',
} as const

/**
 * Una casella del Cielo su telefono (rev. 07/12, richiesta dell'utente: «più intuitivo, veloce,
 * meno scroll»): le otto caselle stanno in una griglia 4 × 2 come le carte di un mazzo. Per ogni
 * casella l'illustrazione (con il filo della rarità e il segno), il pianeta, ATK in rosso e DEF in
 * blu stampati e, in oro, il bonus che riceve nel Cielo; l'Ascendente dice a quante carte dà +1
 * ATK. Vuota: tratteggiata con "+". Un tocco apre il selettore, dove ci sono tutti i dettagli.
 */
export function SkySlotCard({
  slot,
  card,
  bonus,
  ascendantTargets = 0,
  onSelect,
}: {
  slot: DeckSlot
  card: CardDefinition | null
  bonus?: { atk: number; def: number } | 'afterSave'
  /** Per l'Ascendente: quante carte del Cielo hanno il suo segno. */
  ascendantTargets?: number
  onSelect: () => void
}) {
  const isAscendant = slot === 'ASCENDANT'
  const tier = isAscendant ? 'ASCENDANT' : PLANET_TIER[slot as PlanetCode]
  const name = isAscendant ? COPY.ascendant : PLANET_LABELS[slot as PlanetCode]
  const stats = card && !isAscendant ? printedStats(card) : null
  const extra = bonus && bonus !== 'afterSave' ? bonus : null

  return (
    <button
      type="button"
      onClick={onSelect}
      aria-label={COPY.open(name, card?.name ?? null)}
      className="flex w-full min-w-0 cursor-pointer flex-col items-center gap-1 border-0 bg-transparent p-0 text-center"
    >
      <span
        aria-hidden="true"
        className={`relative flex aspect-[56/76] w-full items-center justify-center overflow-hidden rounded-[6px] inset-ring ${
          card
            ? `bg-bg-deep/70 ${TIER_RING[tier]}`
            : 'bg-bg-deep/40 [background-image:repeating-linear-gradient(135deg,transparent_0_6px,rgba(217,185,124,0.05)_6px_7px)] inset-ring-gold/35'
        }`}
      >
        {card?.imageUrl ? (
          <img
            src={card.imageUrl}
            alt=""
            className="absolute top-[-52%] left-[-56%] w-[212%] max-w-none"
          />
        ) : (
          <Icon name="aggiungi" size={24} className="text-gold/70" />
        )}
        {card && (
          <span className="absolute top-1 right-1 flex size-5 items-center justify-center rounded-full bg-bg-deep/85 font-symbol text-[0.75rem] text-gold-bright">
            {SIGN_GLYPHS[card.sign]}
          </span>
        )}
      </span>
      <span
        className={`flex max-w-full items-center gap-0.5 truncate font-display text-[0.75rem] font-bold tracking-[0.02em] ${TIER_TEXT[tier]}`}
      >
        {!isAscendant && (
          // Sotto i 360 px il simbolo non ci sta: resta il nome nel colore della rarità
          <span
            aria-hidden="true"
            className="font-symbol text-[0.75rem] font-normal max-[22.5rem]:hidden"
          >
            {PLANET_GLYPHS[slot as PlanetCode]}
          </span>
        )}
        {isAscendant ? (
          <>
            <span className="max-[22.5rem]:hidden">{name}</span>
            <span aria-hidden="true" className="hidden max-[22.5rem]:inline">
              {COPY.ascendantShortLabel}
            </span>
          </>
        ) : (
          name
        )}
      </span>
      {stats ? (
        <span className="flex items-center gap-1 font-display text-[0.8125rem] leading-none font-black tabular-nums">
          <span className="text-atk">{stats.atk.value}</span>
          <span aria-hidden="true" className="text-text-muted">
            ·
          </span>
          <span className="text-def">{stats.def.value}</span>
        </span>
      ) : (
        <span className="leading-none text-text-muted type-caption">
          {card ? COPY.ascendantShort(ascendantTargets) : COPY.empty}
        </span>
      )}
      {/* Il bonus nel Cielo sotto il suo valore, nello stesso colore: rosso ATK, blu DEF */}
      <span className="flex h-3.5 items-center gap-1.5 leading-none font-bold type-caption">
        {extra && extra.atk > 0 && <span className="text-atk">+{extra.atk}</span>}
        {extra && extra.def > 0 && <span className="text-def">+{extra.def}</span>}
        {extra && (extra.atk > 0 || extra.def > 0) && (
          <span className="sr-only">{COPY.bonus(extra.atk, extra.def)}</span>
        )}
      </span>
    </button>
  )
}
