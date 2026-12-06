import { GameCard } from '@/components/game/GameCard'
import { Icon } from '@/components/ui/Icon'
import { LineTitle } from '@/components/ui/LineTitle'
import type { CardDefinition } from '@/features/cards/types'
import { PROFILE_COPY as COPY } from '@/features/player/messages'
import { SHOWCASE_MAX } from '@/features/player/profile'

/** Proprietà di {@link Showcase}. */
export interface ShowcaseProps {
  /** Le carte da mostrare, nell'ordine. */
  cards: CardDefinition[]
  /** Sotto il titolo (es. "Le tue carte più rare…"). */
  note?: string
  /** Se c'è, la vetrina è la tua: "Modifica ›" e i posti liberi a sagoma. */
  onEdit?: () => void
  /** Testo quando non ci sono carte. */
  emptyText: string
}

/**
 * Vetrina del profilo (tavole Profilo e Profilo-Pubblico): fino a 6 carte scelte dal giocatore.
 * Sulla propria, i posti liberi hanno la sagoma di una carta e in alto c'è "Modifica ›".
 */
export function Showcase({ cards, note, onEdit, emptyText }: ShowcaseProps) {
  const free = onEdit && cards.length > 0 ? SHOWCASE_MAX - cards.length : 0
  return (
    <section aria-labelledby="vetrina" className="flex flex-col gap-3">
      <div className="flex items-center gap-4">
        <span id="vetrina" className="flex min-w-0 flex-1">
          <LineTitle textClassName="type-h2">{COPY.showcase}</LineTitle>
        </span>
        {onEdit && (
          <button
            type="button"
            onClick={onEdit}
            aria-label={COPY.editLabel}
            className="shrink-0 cursor-pointer border-0 bg-transparent p-0 text-gold-bright type-meta-strong hover:underline"
          >
            {COPY.edit} ›
          </button>
        )}
      </div>
      {note && <p className="text-text-muted type-meta">{note}</p>}
      {cards.length === 0 ? (
        <p className="text-text-soft type-body">{emptyText}</p>
      ) : (
        // Le carte non superano l'altezza dello schermo basso: la pagina non deve scorrere
        <ul className="grid grid-cols-3 gap-3 sm:grid-cols-6 [@media(max-height:46rem)]:max-w-[34rem] [@media(max-height:50rem)]:max-w-[44rem]">
          {cards.map((card) => (
            <li key={card.id}>
              <GameCard size="fluid" imageUrl={card.imageUrl} label={card.name} aura={card.tier} />
            </li>
          ))}
          {Array.from({ length: free }, (_, i) => (
            <li key={`libero-${i}`} className="max-sm:hidden">
              <span
                aria-label={COPY.freeSlot}
                className="flex aspect-(--za-card-ratio) items-center justify-center rounded-(--za-card-radius) border border-dashed border-gold/30 bg-bg-deep/40 text-gold/50"
              >
                <Icon name="carta" size={20} />
              </span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
