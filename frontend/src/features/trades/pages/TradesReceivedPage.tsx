import { useSuspenseQueries } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { PATHS } from '@/app/paths'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { LineTitle } from '@/components/ui/LineTitle'
import { collectionQuery } from '@/features/collection/queries'
import { CardSlot } from '@/features/trades/components/CardSlot'
import { ReceivedTradeTile } from '@/features/trades/components/ReceivedTradeTile'
import { TradeProposalDialog } from '@/features/trades/components/TradeProposalDialog'
import { TradeRow } from '@/features/trades/components/TradeRow'
import { TRADES_COPY } from '@/features/trades/messages'
import { tradesQuery } from '@/features/trades/queries'
import { tradableCopiesCount } from '@/features/trades/tradable'

/** Quanti scambi chiusi mostrare in "Ultimi scambi" prima di "Tutti i conclusi". */
const LATEST = 3

/**
 * Scambi · Ricevuti (S08, tavole Scambi e Scambi-Vuota): le proposte a cui rispondere, ognuna
 * con "Rispondi", e gli ultimi scambi chiusi. Se nessuno ti ha proposto niente, il tavolo vuoto
 * con quante copie hai da scambiare.
 */
export function TradesReceivedPage() {
  const [{ data: incoming }, { data: closed }, { data: collection }] = useSuspenseQueries({
    queries: [tradesQuery('RECEIVED'), tradesQuery('CLOSED'), collectionQuery],
  })
  const received = incoming.filter((trade) => trade.status === 'PENDING')
  const copies = tradableCopiesCount(collection)
  // Si arriva anche con una proposta da aprire subito ("Rispondi" nella Home): ?proposta=id
  const [params, setParams] = useSearchParams()
  const [open, setOpenState] = useState<number | null>(() => {
    const id = Number(params.get('proposta'))
    return Number.isInteger(id) && id > 0 ? id : null
  })
  const setOpen = (id: number | null) => {
    setOpenState(id)
    if (id === null && params.has('proposta')) setParams({}, { replace: true })
  }

  return (
    <>
      {/* Le proposte possono essere tante: scorrono sotto il titolo, che resta fermo */}
      <section
        aria-labelledby="da-rispondere"
        className={`flex flex-col gap-4 ${received.length > 0 ? 'min-h-0 flex-[0_1_auto]' : 'shrink-0'}`}
      >
        <div id="da-rispondere" className="flex shrink-0">
          <LineTitle stretch textClassName="type-h2">
            {TRADES_COPY.toAnswer}
          </LineTitle>
        </div>
        {received.length === 0 ? (
          <div className="flex flex-col items-center gap-4 py-8 text-center max-sm:gap-2 max-sm:py-5">
            <span className="grid w-full max-w-[33rem] grid-cols-5 gap-2 max-sm:hidden sm:gap-3">
              {Array.from({ length: 5 }, (_, i) => (
                <CardSlot key={i} fluid />
              ))}
            </span>
            <h2 className="mt-2 type-h2 tracking-[0.08em] text-gold-bright uppercase">
              {TRADES_COPY.emptyTable.title}
            </h2>
            <p className="text-text type-body">
              {TRADES_COPY.emptyTable.text}
              {copies > 0 && (
                <span className="max-sm:hidden"> {TRADES_COPY.emptyTable.copies(copies)}</span>
              )}
            </p>
          </div>
        ) : (
          <ul className="-mr-3 flex min-h-0 flex-col gap-4 pr-3 xl:overflow-y-auto xl:overscroll-contain">
            {received.map((trade) => (
              <li key={trade.id}>
                <ReceivedTradeTile trade={trade} onAnswer={() => setOpen(trade.id)} />
              </li>
            ))}
          </ul>
        )}
      </section>

      {closed.length > 0 && (
        <ScrollPanel
          title={TRADES_COPY.latest}
          aside={
            closed.length > LATEST && (
              <Link
                to={PATHS.tradesClosed}
                className="hit-area relative shrink-0 text-gold-bright no-underline type-meta-strong hover:underline"
              >
                {TRADES_COPY.allClosed} ›
              </Link>
            )
          }
        >
          {closed.slice(0, LATEST).map((trade) => (
            <TradeRow key={trade.id} trade={trade} />
          ))}
        </ScrollPanel>
      )}

      {open !== null && <TradeProposalDialog tradeId={open} onClose={() => setOpen(null)} />}
    </>
  )
}
