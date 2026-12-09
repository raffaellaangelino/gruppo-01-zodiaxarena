import { GameCard } from '@/components/game/GameCard'
import { Icon } from '@/components/ui/Icon'
import { useCatalog } from '@/features/cards/queries'
import { TRADES_COPY } from '@/features/trades/messages'
import type { TradeCard } from '@/features/trades/types'

/** Le miniature di un lato: una carta per copia, come le vedrà chi riceve. */
function Side({ cards, label }: { cards: TradeCard[]; label: string }) {
  const { byId } = useCatalog()
  const copies = cards.flatMap(({ cardId, quantity }) =>
    Array.from({ length: quantity }, (_, i) => ({ cardId, key: `${cardId}-${i}` })),
  )
  return (
    <span className="flex items-center gap-1" aria-label={label}>
      {copies.map(({ cardId, key }) => {
        const card = byId.get(cardId)
        return (
          <GameCard
            key={key}
            size="xs"
            imageUrl={card?.imageUrl ?? null}
            label={card?.name ?? 'Carta'}
          />
        )
      })}
    </span>
  )
}

/**
 * Le carte di uno scambio in una riga (tavole Scambi, -Inviati, -Conclusi): quelle che dai, la
 * freccia dello scambio, quelle che ricevi. Per gli screen reader i due lati hanno il nome.
 */
export function TradeStrip({ give, receive }: { give: TradeCard[]; receive: TradeCard[] }) {
  const { byId } = useCatalog()
  const names = (cards: TradeCard[]) =>
    cards.map((c) => byId.get(c.cardId)?.name ?? 'carta').join(', ')
  return (
    <span className="flex shrink-0 items-center gap-2">
      <Side cards={give} label={`${TRADES_COPY.give}: ${names(give)}`} />
      <Icon name="scambi" size={16} className="shrink-0 text-text-muted" />
      <Side cards={receive} label={`${TRADES_COPY.receive}: ${names(receive)}`} />
    </span>
  )
}
