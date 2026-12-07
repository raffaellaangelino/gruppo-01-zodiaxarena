import { useState } from 'react'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { SelectField } from '@/components/ui/SelectField'
import { TradeRow } from '@/features/trades/components/TradeRow'
import { useProgressiveList } from '@/hooks/useProgressiveList'
import { TRADES_COPY } from '@/features/trades/messages'
import { useTrades } from '@/features/trades/queries'
import type { Trade, TradeStatus } from '@/features/trades/types'

/** Esiti filtrabili dello storico, nell'ordine della tavola. */
const OUTCOMES: { value: TradeStatus; label: string }[] = [
  { value: 'COMPLETED', label: 'Conclusi' },
  { value: 'DECLINED', label: 'Rifiutati' },
  { value: 'INVALID', label: 'Non più validi' },
  { value: 'EXPIRED', label: 'Scaduti' },
  { value: 'WITHDRAWN', label: 'Ritirati' },
]

/**
 * Scambi · Conclusi (tavola Scambi-Conclusi): lo storico con l'esito di ogni scambio e
 * "Riproponi" per quelli non andati, con il filtro per esito.
 */
export function TradesClosedPage() {
  const closed = useTrades('CLOSED')
  const [outcome, setOutcome] = useState<TradeStatus | 'ALL'>('ALL')
  const shown = outcome === 'ALL' ? closed : closed.filter((t) => t.status === outcome)

  if (closed.length === 0) {
    return <p className="py-10 text-center text-text-muted type-body">{TRADES_COPY.emptyClosed}</p>
  }

  return (
    <ScrollPanel
      title={TRADES_COPY.history}
      aside={
        <SelectField
          variant="filter"
          label={TRADES_COPY.outcome}
          placeholder={TRADES_COPY.outcome}
          value={outcome}
          onValueChange={(v) => setOutcome(v as TradeStatus | 'ALL')}
          options={[{ value: 'ALL', label: TRADES_COPY.allOutcomes }, ...OUTCOMES]}
          className="shrink-0"
        />
      }
    >
      {shown.length === 0 ? (
        <li className="py-6 text-text-muted type-body">Nessuno scambio con questo esito.</li>
      ) : (
        // Cambiando esito la lista riparte dalle prime righe
        <ClosedRows key={outcome} trades={shown} />
      )}
    </ScrollPanel>
  )
}

/** Le righe dello storico, a blocchi di 20 man mano che si scorre (possono essere centinaia). */
function ClosedRows({ trades }: { trades: Trade[] }) {
  const { count, more, sentinel } = useProgressiveList(trades.length)
  return (
    <>
      {trades.slice(0, count).map((trade) => (
        <TradeRow key={trade.id} trade={trade} />
      ))}
      {more && <li ref={sentinel} aria-hidden="true" className="h-px" />}
    </>
  )
}
