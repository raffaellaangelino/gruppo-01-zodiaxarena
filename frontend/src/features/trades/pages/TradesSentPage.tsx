import type { ReactNode } from 'react'
import { useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { useToast } from '@/components/overlay/toast'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { withdrawTrade } from '@/features/trades/api'
import { TradeRow } from '@/features/trades/components/TradeRow'
import { useProgressiveList } from '@/hooks/useProgressiveList'
import { TRADES_COPY } from '@/features/trades/messages'
import { refreshTrades, useTrades } from '@/features/trades/queries'
import type { Trade } from '@/features/trades/types'
import { ApiError } from '@/lib/http'

/**
 * Scambi · Inviati (tavola Scambi-Inviati): le proposte in attesa di risposta, con Ritira, e
 * quelle da rifare perché una carta non c'era più. Invio e ritiro si confermano con un avviso.
 */
export function TradesSentPage() {
  const sent = useTrades('SENT')
  const queryClient = useQueryClient()
  const toast = useToast()
  const [withdrawing, setWithdrawing] = useState<number | null>(null)
  const [failed, setFailed] = useState<{ id: number; text: string } | null>(null)

  async function withdraw(trade: Trade) {
    setWithdrawing(trade.id)
    setFailed(null)
    try {
      await withdrawTrade(trade.id)
      toast({ title: `Proposta a ${trade.counterpart.nickname} ritirata` })
    } catch (error) {
      setFailed({
        id: trade.id,
        text:
          error instanceof ApiError && error.status === 409
            ? `${trade.counterpart.nickname} ha già risposto: la proposta non è più in attesa.`
            : TRADES_COPY.actionFailed,
      })
    } finally {
      await refreshTrades(queryClient)
      setWithdrawing(null)
    }
  }

  const pending = sent.filter((t) => t.status === 'PENDING')
  const redo = sent.filter((t) => t.status === 'INVALID')

  const section = (title: string, items: Trade[]) =>
    items.length > 0 && (
      <ScrollPanel title={title}>
        <ProgressiveRows
          items={items}
          row={(trade) => (
            <TradeRow
              key={trade.id}
              trade={trade}
              onWithdraw={() => withdraw(trade)}
              withdrawing={withdrawing === trade.id}
              error={failed?.id === trade.id ? failed.text : undefined}
            />
          )}
        />
      </ScrollPanel>
    )

  return (
    <>
      {pending.length === 0 && redo.length === 0 ? (
        <p className="py-10 text-center text-text-muted type-body">{TRADES_COPY.emptySent}</p>
      ) : (
        <>
          {section(TRADES_COPY.pendingSection, pending)}
          {section(TRADES_COPY.redoSection, redo)}
        </>
      )}
    </>
  )
}

/** Le righe a blocchi di 20 man mano che si scorre (le proposte possono essere tante). */
function ProgressiveRows({ items, row }: { items: Trade[]; row: (trade: Trade) => ReactNode }) {
  const { count, more, sentinel } = useProgressiveList(items.length)
  return (
    <>
      {items.slice(0, count).map(row)}
      {more && <li ref={sentinel} aria-hidden="true" className="h-px" />}
    </>
  )
}
