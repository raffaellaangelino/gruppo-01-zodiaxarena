import { useState } from 'react'
import { GameCard } from '@/components/game/GameCard'
import { Dialog } from '@/components/overlay/Dialog'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { Switch } from '@/components/ui/Switch'
import { TIER_LABELS } from '@/domain/labels'
import { useRecycle } from '@/features/collection/queries'
import type { RecyclableEntry } from '@/features/collection/recycle'
import type { RecycleResult } from '@/features/collection/api'
import { plural } from '@/lib/plural'
import { CreditAmount } from '@/components/ui/CreditAmount'

/** Colore della rarità sotto il nome (token dei tier, versione testo). */
const TIER_TEXT = {
  COMMON: 'text-tier-comune-text',
  RARE: 'text-tier-rara-text',
  EPIC: 'text-tier-epica-text',
  LEGENDARY: 'text-tier-leggendaria-text',
  ASCENDANT: 'text-tier-ascendente-text',
} as const

/** Proprietà di {@link RecycleDialog}. */
export interface RecycleDialogProps {
  /** Le carte con copie riciclabili. */
  items: RecyclableEntry[]
  /** Carta da cui si parte (dal dettaglio): scelta 1 copia di lei sola. Senza, tutti i doppioni. */
  startWith?: number
  onClose: () => void
  /** Dopo il riciclo: la pagina scrive l'esito. */
  onDone: (result: RecycleResult, copies: number) => void
}

/**
 * Ricicla i doppioni (tavola Collezione-Riciclo, X07): per ogni carta quante ne possiedi e quante
 * in più, quante riciclarne (− / +, mai oltre le copie in più: l'ultima copia e quelle nel Cielo
 * restano), il valore. "Tutti i doppioni" le sceglie tutte. Se una carta è in una tua proposta di
 * scambio, lo dice prima. In fondo il totale e "Ricicla n carte": non si può annullare, quindi
 * passa sempre da qui, anche quando si parte dal dettaglio di una carta.
 * La lista scorre dentro la finestra; titolo e totale restano fermi.
 */
export function RecycleDialog({ items, startWith, onClose, onDone }: RecycleDialogProps) {
  const recycle = useRecycle()
  const [chosen, setChosen] = useState<ReadonlyMap<number, number>>(
    () =>
      new Map(
        startWith === undefined
          ? items.map((i) => [i.entry.card.id, i.recyclable])
          : [[startWith, 1]],
      ),
  )
  const shown = startWith === undefined ? items : items.filter((i) => i.entry.card.id === startWith)
  const all = shown.every((i) => (chosen.get(i.entry.card.id) ?? 0) === i.recyclable)
  const copies = [...chosen.values()].reduce((s, n) => s + n, 0)
  const credits = shown.reduce((s, i) => s + (chosen.get(i.entry.card.id) ?? 0) * i.value, 0)
  const inTrade = shown.filter((i) => i.owned.inOpenTrade && (chosen.get(i.entry.card.id) ?? 0) > 0)

  function set(cardId: number, n: number) {
    const next = new Map(chosen)
    next.set(cardId, n)
    setChosen(next)
  }

  function submit() {
    const payload = [...chosen]
      .filter(([, n]) => n > 0)
      .map(([cardId, quantity]) => ({ cardId, quantity }))
    recycle.mutate(payload, { onSuccess: (result) => onDone(result, copies) })
  }

  return (
    <Dialog sheet label="Ricicla i doppioni" onClose={onClose} className="max-w-[48rem]">
      <div className="flex max-h-[calc(100dvh-4rem)] flex-col px-6 pt-8 pb-6 max-md:max-h-[88dvh] md:px-10">
        <header className="flex shrink-0 flex-wrap items-end justify-between gap-x-6 gap-y-3 pr-12">
          <span className="flex flex-col gap-2">
            <h2 className="text-text type-h1-m md:type-h1">Ricicla i doppioni</h2>
            <p className="text-text-soft type-body">
              L&apos;ultima copia resta sempre tua e il tuo Cielo non cambia.
            </p>
          </span>
          {shown.length > 1 && (
            <Switch
              checked={all}
              onChange={(on) =>
                setChosen(new Map(shown.map((i) => [i.entry.card.id, on ? i.recyclable : 0])))
              }
            >
              Tutti i doppioni
            </Switch>
          )}
        </header>

        <ul className="mt-4 -mr-3 min-h-0 flex-1 overflow-y-auto overscroll-contain border-t border-line-soft pr-3">
          {shown.map(({ entry, owned, recyclable, value }) => {
            const { card } = entry
            const n = chosen.get(card.id) ?? 0
            return (
              <li
                key={card.id}
                className="grid grid-cols-[auto_minmax(0,1fr)_auto] items-center gap-x-4 gap-y-2 border-b border-line-soft py-3 md:grid-cols-[auto_minmax(0,1fr)_7rem_auto_6rem]"
              >
                <GameCard size="xs" imageUrl={card.imageUrl} label={card.name} />
                <span className="flex min-w-0 flex-col">
                  <span className="truncate text-text type-body-strong">{card.name}</span>
                  <span
                    className={`flex items-center gap-1.5 type-eyebrow tracking-[0.1em] uppercase ${TIER_TEXT[card.tier]}`}
                  >
                    <span aria-hidden="true" className="size-1.5 rounded-full bg-current" />
                    {TIER_LABELS[card.tier]}
                  </span>
                </span>
                <span className="hidden flex-col text-text-muted type-meta md:flex">
                  <span>
                    possiedi <b className="text-text">{owned.quantity}</b>
                  </span>
                  <span>
                    in più <b className="text-text">{recyclable}</b>
                  </span>
                </span>
                <fieldset className="m-0 flex min-w-0 items-center gap-3 border-0 p-0">
                  <legend className="sr-only">Copie da riciclare di {card.name}</legend>
                  <button
                    type="button"
                    aria-label={`Una copia in meno di ${card.name}`}
                    disabled={n === 0}
                    onClick={() => set(card.id, n - 1)}
                    className="flex size-8 cursor-pointer items-center justify-center rounded-full border-0 bg-transparent text-gold-bright inset-ring inset-ring-gold/60 disabled:cursor-default disabled:text-text-muted disabled:inset-ring-line-soft"
                  >
                    <Icon name="rimuovi" size={14} />
                  </button>
                  <output
                    aria-label={`Copie da riciclare di ${card.name}`}
                    className="w-5 text-center text-text tabular-nums type-body-strong"
                  >
                    {n}
                  </output>
                  <button
                    type="button"
                    aria-label={`Una copia in più di ${card.name}`}
                    disabled={n >= recyclable}
                    onClick={() => set(card.id, n + 1)}
                    className="flex size-8 cursor-pointer items-center justify-center rounded-full border-0 bg-transparent text-gold-bright inset-ring inset-ring-gold/60 disabled:cursor-default disabled:text-text-muted disabled:inset-ring-line-soft"
                  >
                    <Icon name="aggiungi" size={14} />
                  </button>
                </fieldset>
                <span className="col-start-3 flex flex-col items-end text-right md:col-start-auto">
                  <span className="text-text-muted type-meta">{value} l&apos;una</span>
                  <b className="text-gold-bright tabular-nums type-body-strong">+{n * value}</b>
                </span>
              </li>
            )
          })}
        </ul>

        {inTrade.length > 0 && (
          <p className="mt-3 flex shrink-0 items-start gap-2 rounded-thumb bg-bg-deep/50 px-4 py-3 text-text-soft type-meta">
            <Icon name="info" size={16} className="mt-0.5 shrink-0 text-gold" />
            <span>
              {inTrade.map((i) => i.entry.card.name).join(', ')}{' '}
              {inTrade.length === 1 ? 'è' : 'sono'} in una tua proposta di scambio: se non ne
              restano abbastanza copie, quella proposta non sarà più valida.
            </span>
          </p>
        )}
        {recycle.isError && (
          <div className="mt-3 shrink-0">
            <FormAlert>
              Non è andata: le copie sono cambiate nel frattempo o il server non risponde. Riprova.
            </FormAlert>
          </div>
        )}

        <footer className="mt-4 flex shrink-0 flex-wrap items-center gap-x-6 gap-y-3 border-t border-line-soft pt-4">
          <span className="flex min-w-0 flex-1 flex-col">
            <span className="flex flex-wrap items-baseline gap-x-2 text-text-soft type-body">
              Totale: <b className="text-text">{plural(copies, 'carta', 'carte')}</b> →
              <CreditAmount amount={credits} sign="+" size="m" tone="gold" />
            </span>
            <span className="text-text-muted type-meta">Non si può annullare.</span>
          </span>
          <span className="flex gap-3 max-sm:w-full">
            <SecondaryButton onClick={onClose} className="w-36 max-sm:flex-1">
              Annulla
            </SecondaryButton>
            <GoldButton
              onClick={submit}
              disabled={copies === 0}
              busy={recycle.isPending}
              className="w-56 max-sm:flex-1"
            >
              {copies === 0 ? 'Ricicla' : `Ricicla ${plural(copies, 'carta', 'carte')}`}
            </GoldButton>
          </span>
        </footer>
      </div>
    </Dialog>
  )
}
