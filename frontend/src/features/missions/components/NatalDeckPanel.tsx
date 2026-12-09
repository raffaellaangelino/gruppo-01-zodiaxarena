import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { GameCard } from '@/components/game/GameCard'
import { TilePanel } from '@/components/panels/TilePanel'
import { CreditAmount } from '@/components/ui/CreditAmount'
import { Icon } from '@/components/ui/Icon'
import { LineTitle } from '@/components/ui/LineTitle'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import { useCatalog } from '@/features/cards/queries'
import { ProgressLine } from '@/features/missions/components/ProgressLine'
import { NatalDeckDialog } from '@/features/missions/components/NatalDeckDialog'
import { NATAL_COPY as COPY, MISSIONS_COPY } from '@/features/missions/messages'
import type { NatalDeck } from '@/features/missions/natal'
import { natalCardName } from '@/features/missions/natalNames'
import { natalDeckQuery } from '@/features/missions/queries'

/** Il premio, una volta sola: per gli screen reader "200 crediti". */
function Reward({ amount }: { amount: number }) {
  return (
    <span>
      <span className="sr-only">{MISSIONS_COPY.rewardLabel(amount)}</span>
      <span aria-hidden="true">
        <CreditAmount amount={amount} size="s" label={false} sign="+" />
      </span>
    </span>
  )
}

/** Le 8 carte in fila, piccole: quelle che non hai sono spente. */
function NatalCards({ deck }: { deck: NatalDeck }) {
  const { byId } = useCatalog()
  return (
    // Otto colonne uguali, al massimo 40 px (la taglia xs): su telefono le carte si stringono
    <ul className="grid w-90.5 max-w-full shrink-0 grid-cols-8 gap-1.5">
      {deck.cards.map((card) => (
        <li key={`${card.planet ?? 'ASC'}-${card.sign}`} className="min-w-0 [&>.game-card]:w-full!">
          <GameCard
            size="xs"
            imageUrl={card.cardId ? (byId.get(card.cardId)?.imageUrl ?? null) : null}
            label={natalCardName(card)}
            missing={!card.owned}
          />
        </li>
      ))}
    </ul>
  )
}

/**
 * Mazzo natale nelle Missioni (missione una tantum, `GET /api/missions/natal`). Prima di sceglierlo:
 * cos'è, il premio e "Scopri il tuo mazzo natale", che apre la finestra con l'anteprima. Dopo: le 8
 * carte (spente quelle che mancano), quante ne hai e quali ti mancano per nome; completato, il
 * premio ricevuto. I crediti arrivano da soli.
 */
export function NatalDeckPanel() {
  const query = useQuery(natalDeckQuery)
  const [open, setOpen] = useState(false)
  const deck = query.data

  // Finché non arriva non occupa spazio: le altre missioni non aspettano
  if (query.isPending) return null

  return (
    <TilePanel aria-label={COPY.title} className="shrink-0">
      <div className="flex flex-col gap-3 px-6 pt-5 pb-4">
        <div className="flex items-center gap-4">
          <LineTitle stretch>{COPY.title}</LineTitle>
          <span className="shrink-0 text-text-muted type-caption">{COPY.once}</span>
        </div>

        {!deck ? (
          <p className="flex flex-wrap items-center gap-x-3 gap-y-1 text-text-muted type-meta">
            {COPY.loadFailed}
            <TertiaryButton onClick={() => void query.refetch()}>{COPY.retry}</TertiaryButton>
          </p>
        ) : !deck.configured ? (
          <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
            <p className="min-w-60 flex-1 text-text-soft type-meta">{COPY.intro}</p>
            {/* Telefono: il premio sopra a destra e il pulsante a tutta larghezza (il testo non ci
                stava accanto al premio e usciva dalla cornice) */}
            <div className="flex items-center gap-4 max-sm:w-full max-sm:flex-col-reverse max-sm:items-stretch max-sm:gap-2">
              <SecondaryButton onClick={() => setOpen(true)} className="min-w-0">
                {COPY.discover}
              </SecondaryButton>
              <span className="max-sm:self-end">
                <Reward amount={deck.reward} />
              </span>
            </div>
          </div>
        ) : (
          <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
            <NatalCards deck={deck} />
            <NatalStatus deck={deck} />
          </div>
        )}
      </div>
      {open && <NatalDeckDialog onClose={() => setOpen(false)} />}
    </TilePanel>
  )
}

/** Sotto le carte: completato, oppure quante ne hai, quali mancano e il premio. */
function NatalStatus({ deck }: { deck: NatalDeck }) {
  if (deck.completed)
    return (
      <p className="flex min-w-60 flex-1 items-center gap-1.5 text-success type-meta-strong">
        <Icon name="conferma" size={16} />
        {COPY.completed(deck.reward)}
      </p>
    )
  const total = deck.progress?.total ?? deck.cards.length
  const done = deck.progress?.done ?? deck.cards.filter((c) => c.owned).length
  const missing = deck.cards.filter((c) => !c.owned)
  return (
    <div className="grid min-w-60 flex-1 grid-cols-[minmax(0,1fr)_auto] items-center gap-x-5 gap-y-1.5">
      <ProgressLine title={COPY.title} progress={{ done, total }} />
      <Reward amount={deck.reward} />
      <p className="col-span-2 text-text-muted type-meta">
        {missing.length === 0 ? (
          COPY.allOwned
        ) : (
          <>
            {COPY.missing}:{' '}
            <span className="text-text-soft">{missing.map(natalCardName).join(' · ')}</span>
          </>
        )}
      </p>
    </div>
  )
}
