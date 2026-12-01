import { Suspense } from 'react'
import { Outlet, useLocation } from 'react-router'
import { PageErrorBoundary } from '@/app/PageErrorBoundary'
import { PageLoading } from '@/app/PageLoading'
import { PATHS } from '@/app/paths'
import { GameBar } from '@/app/shell/GameBar'
import { MobileHeader } from '@/app/shell/MobileHeader'
import { MobileTabBar } from '@/app/shell/MobileTabBar'
import { MockDataNotice } from '@/app/shell/MockDataNotice'
import { IncomingToasts } from '@/features/notifications/components/IncomingToasts'
import { LiveEvents } from '@/features/live/LiveEvents'
import { useAuth } from '@/features/auth/useAuth'
import { getJwtSubject } from '@/lib/jwt'
import { MEDIA } from '@/config/breakpoints'
import { shouldUseMocks } from '@/config/env'
import { usePlayerSummary } from '@/features/player/queries'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import './shell.css'

/**
 * Guscio delle pagine interne: barra di gioco su desktop (da 1280 px), intestazione e barra
 * in basso su mobile e tablet. Le pagine si disegnano nell'`Outlet` e usano `--shell-top` e
 * `--shell-bottom` per lasciare spazio alle barre. Va dentro `BootGate`, che ha già caricato
 * il riepilogo del giocatore.
 */
export function AppShell() {
  const player = usePlayerSummary()
  const isDesktop = useMediaQuery(MEDIA.desktop)
  const { pathname } = useLocation()
  const { token } = useAuth()
  // Un altro account (cambiato in un'altra scheda) riapre lo stream con i suoi eventi
  const account = token ? getJwtSubject(token) : null
  // Con i dati di esempio attivi tutto è finto (tranne la Guida, che non ha dati). Con il backend
  // vero la Home, finché non c'è il suo endpoint, si compone dalle API che esistono e nasconde il
  // resto (`features/home/compose`): niente di finto da segnalare.
  const showsSampleData = shouldUseMocks() && pathname !== PATHS.guide

  return (
    <div className="app-shell min-h-dvh">
      {isDesktop ? (
        <GameBar player={player} />
      ) : (
        <>
          <MobileHeader player={player} />
          <MobileTabBar player={player} />
        </>
      )}
      <PageErrorBoundary>
        <Suspense fallback={<PageLoading />}>
          <Outlet />
        </Suspense>
      </PageErrorBoundary>
      {showsSampleData && <MockDataNotice />}
      {/* Sfide e scambi in arrivo come avvisi; non nel Rotolo e nell'arena, per non interrompere */}
      <IncomingToasts />
      {account && <LiveEvents key={account} />}
    </div>
  )
}
