import { Outlet } from 'react-router'
import { PATHS } from '@/app/paths'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { PageTabs } from '@/components/navigation/PageTabs'
import { GoldButton } from '@/components/ui/GoldButton'
import { TRADE_SEARCH_ID, TradeWithPanel } from '@/features/trades/components/TradeWithPanel'
import { TRADES_COPY } from '@/features/trades/messages'
import { useTrades } from '@/features/trades/queries'

/**
 * Cornice della sezione Scambi (tavole Scambi, -Inviati, -Conclusi, -Vuota): titolo, schede
 * Ricevuti (con il numero di quelli a cui rispondere), Inviati e Conclusi, "Proponi uno scambio"
 * a destra; sotto, la scheda aperta e il pannello "Scambia con".
 *
 * Su desktop la sezione sta in uno schermo: scorrono solo le liste dentro i loro pannelli.
 * "Proponi uno scambio" porta il cursore nella ricerca del pannello: il primo passo è scegliere
 * con chi, il tavolo si apre dopo.
 */
export function TradesLayout() {
  const toAnswer = useTrades('RECEIVED').filter((t) => t.status === 'PENDING').length

  function startTrade() {
    const field = document.getElementById(TRADE_SEARCH_ID)
    field?.scrollIntoView({ block: 'center', behavior: 'smooth' })
    field?.focus({ preventScroll: true })
  }

  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-(--shell-top) pb-(--shell-bottom) xl:h-dvh xl:px-8">
      <title>Scambi · Zodiax Arena</title>
      <PorticoBackdrop />
      <header className="flex flex-wrap items-end justify-between gap-x-10 gap-y-4 pt-6 xl:pt-8">
        <div className="flex flex-wrap items-end gap-x-10 gap-y-2">
          <h1 className="text-text type-h1-m xl:type-h1">{TRADES_COPY.title}</h1>
          <PageTabs
            label="Sezioni degli scambi"
            tabs={[
              { to: PATHS.trades, label: TRADES_COPY.tabs.received, count: toAnswer },
              { to: PATHS.tradesSent, label: TRADES_COPY.tabs.sent },
              { to: PATHS.tradesClosed, label: TRADES_COPY.tabs.closed },
            ]}
          />
        </div>
        <GoldButton onClick={startTrade} className="w-66 max-sm:w-full">
          {TRADES_COPY.propose}
        </GoldButton>
      </header>
      <div className="mt-6 grid min-h-0 flex-1 gap-8 pb-4 xl:grid-cols-[minmax(0,1fr)_27rem] xl:pb-8">
        <div className="flex min-h-0 min-w-0 flex-col gap-6">
          <Outlet />
        </div>
        <div className="flex min-h-0 flex-col">
          <TradeWithPanel />
        </div>
      </div>
    </main>
  )
}
