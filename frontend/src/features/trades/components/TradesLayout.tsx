import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Outlet, useLocation } from 'react-router'
import { Dialog } from '@/components/overlay/Dialog'
import { MEDIA } from '@/config/breakpoints'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { PATHS } from '@/app/paths'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { PageTabs } from '@/components/navigation/PageTabs'
import { GoldButton } from '@/components/ui/GoldButton'
import { TRADE_SEARCH_ID, TradeWithPanel } from '@/features/trades/components/TradeWithPanel'
import { TRADES_COPY } from '@/features/trades/messages'
import { tradesQuery } from '@/features/trades/queries'
import { PageHeader } from '@/components/layout/PageHeader'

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
  const received = useQuery(tradesQuery('RECEIVED')).data
  const toAnswer = received?.filter((trade) => trade.status === 'PENDING').length

  // Telefono e tablet (rev. 07/12, richiesta dell'utente): «Proponi uno scambio» apre un foglio con
  // gli stessi contenuti del pannello, invece di portare giù fino alla ricerca
  const isDesktop = useMediaQuery(MEDIA.desktop)
  const [sheet, setSheet] = useState(false)
  // Scelto l'amico si apre il tavolo: il foglio si chiude da solo quando cambia la pagina
  const location = useLocation()
  const [openedAt, setOpenedAt] = useState(location.key)
  if (sheet && openedAt !== location.key) {
    setSheet(false)
    setOpenedAt(location.key)
  }

  function startTrade() {
    if (!isDesktop) {
      setOpenedAt(location.key)
      return setSheet(true)
    }
    const field = document.getElementById(TRADE_SEARCH_ID)
    field?.scrollIntoView({ block: 'center', behavior: 'smooth' })
    field?.focus({ preventScroll: true })
  }

  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-(--shell-top) pb-(--shell-bottom) xl:h-dvh xl:px-8">
      <title>Scambi · Zodiax Arena</title>
      <PorticoBackdrop />
      <PageHeader
        title={TRADES_COPY.title}
        tabs={
          <PageTabs
            label="Sezioni degli scambi"
            tabs={[
              { to: PATHS.trades, label: TRADES_COPY.tabs.received, count: toAnswer },
              { to: PATHS.tradesSent, label: TRADES_COPY.tabs.sent },
              { to: PATHS.tradesClosed, label: TRADES_COPY.tabs.closed },
            ]}
          />
        }
        aside={
          <GoldButton onClick={startTrade} className="w-66 max-sm:w-full">
            {TRADES_COPY.propose}
          </GoldButton>
        }
      />
      <div className="mt-6 grid min-h-0 flex-1 grid-cols-[minmax(0,1fr)] gap-8 pb-4 xl:grid-cols-[minmax(0,1fr)_27rem] xl:pb-8">
        <div className="flex min-h-0 min-w-0 flex-col gap-6">
          <Outlet />
        </div>
        {isDesktop && (
          <div className="flex min-h-0 flex-col">
            <TradeWithPanel />
          </div>
        )}
      </div>
      {sheet && !isDesktop && (
        <Dialog
          sheet
          label={TRADES_COPY.tradeWith}
          onClose={() => setSheet(false)}
          className="max-w-[36rem]"
        >
          <TradeWithPanel inSheet />
        </Dialog>
      )}
    </main>
  )
}
