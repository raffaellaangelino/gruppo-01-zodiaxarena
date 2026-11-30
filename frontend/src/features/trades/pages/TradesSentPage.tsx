import { useEffect, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { useLocation, useNavigate } from 'react-router'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { Icon } from '@/components/ui/Icon'
import { withdrawTrade } from '@/features/trades/api'
import { TradeRow } from '@/features/trades/components/TradeRow'
import { TRADES_COPY } from '@/features/trades/messages'
import { refreshTrades, useTrades } from '@/features/trades/queries'
import type { Trade } from '@/features/trades/types'
import { ApiError } from '@/lib/http'

/** Stato della navigazione dopo l'invio di una proposta: a chi è partita. */
export interface TradeSentState {
  sentTo: string
}

/**
 * Scambi · Inviati (tavola Scambi-Inviati): le proposte in attesa di risposta, con Ritira, e
 * quelle da rifare perché una carta non c'era più. Dopo un invio, in alto la conferma.
 */
export function TradesSentPage() {
  const sent = useTrades('SENT')
  const queryClient = useQueryClient()
  const location = useLocation()
  const navigate = useNavigate()
  // La conferma dell'invio si legge una volta, poi si toglie dallo stato della navigazione.
  const [sentTo] = useState(() => (location.state as TradeSentState | null)?.sentTo)
  useEffect(() => {
    if (location.state) navigate(location.pathname, { replace: true, state: null })
  }, [location.state, location.pathname, navigate])
  const [withdrawing, setWithdrawing] = useState<number | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [failed, setFailed] = useState<{ id: number; text: string } | null>(null)

  async function withdraw(trade: Trade) {
    setWithdrawing(trade.id)
    setFailed(null)
    try {
      await withdrawTrade(trade.id)
      setNotice(`Proposta a ${trade.counterpart.nickname} ritirata.`)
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
        {items.map((trade) => (
          <TradeRow
            key={trade.id}
            trade={trade}
            onWithdraw={() => withdraw(trade)}
            withdrawing={withdrawing === trade.id}
            error={failed?.id === trade.id ? failed.text : undefined}
          />
        ))}
      </ScrollPanel>
    )

  const confirmation = notice ?? (sentTo ? `Ermes porta la tua proposta a ${sentTo}.` : null)

  return (
    <>
      {confirmation && (
        <output className="flex shrink-0 items-center gap-2 text-success type-meta-strong">
          <Icon name="conferma" size={18} />
          {confirmation}
        </output>
      )}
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
