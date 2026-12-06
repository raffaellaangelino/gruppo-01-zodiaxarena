import { Suspense, type CSSProperties } from 'react'
import { Link, Navigate, NavLink, Outlet } from 'react-router'
import { PATHS } from '@/app/paths'
import { PageErrorBoundary } from '@/app/PageErrorBoundary'
import { PageLoading } from '@/app/PageLoading'
import { DesktopBarFrame } from '@/app/shell/BarFrame'
import { GoldClasp } from '@/components/ornaments/GoldClasp'
import { PageTabs } from '@/components/navigation/PageTabs'
import { Icon } from '@/components/ui/Icon'
import { BACKOFFICE_COPY as COPY } from '@/features/backoffice/messages'
import { useIsAdmin } from '@/features/backoffice/useIsAdmin'
import { usePlayerSummary } from '@/features/player/queries'
import '@/app/shell/navigation.css'

const TABS = [
  { to: PATHS.backoffice, label: COPY.tabs.cards },
  { to: PATHS.backofficeAscendants, label: COPY.tabs.ascendants },
  { to: PATHS.backofficePacks, label: COPY.tabs.packs },
  { to: PATHS.backofficeMissions, label: COPY.tabs.missions },
  { to: PATHS.backofficeAdmins, label: COPY.tabs.admins },
] as const

/** Lo spazio della barra: una sola, alta 64, a ogni larghezza (niente barra in basso). */
const SHELL_SPACE = { '--shell-top': 'var(--za-bar-h)', '--shell-bottom': '0px' } as CSSProperties

/**
 * Guscio del backoffice (D-031, tavole Backoffice-*): stessa testata del gioco con le voci
 * dell'area admin (Carte, Ascendenti, Pacchetti, Missioni, Admin), la pillola BACKOFFICE, chi sei e «Torna al gioco». Sfondo piatto, senza scena:
 * è uno strumento. Chi non è admin torna alla Home, come per ogni indirizzo sconosciuto (il
 * backend risponde comunque 404 alle sue richieste).
 *
 * Pensato per il desktop (UX, Backoffice): sotto i 768 px le voci passano in una riga sotto la
 * barra e la pillola si nasconde.
 */
export function BackofficeShell() {
  const isAdmin = useIsAdmin()
  const player = usePlayerSummary()
  if (!isAdmin) return <Navigate to={PATHS.home} replace />

  return (
    <div className="min-h-dvh bg-bg-deep" style={SHELL_SPACE}>
      <DesktopBarFrame>
        <nav aria-label="Backoffice" className="ml-8 flex shrink-0 max-md:hidden">
          {TABS.map((tab) => (
            <NavLink key={tab.to} to={tab.to} className="nav-item shrink-0">
              {({ isActive }) => (
                <>
                  {tab.label}
                  {isActive && <GoldClasp className="nav-item__clasp" />}
                </>
              )}
            </NavLink>
          ))}
        </nav>
        <div className="ml-auto flex shrink-0 items-center gap-5 pl-4">
          <span className="inline-flex h-7 items-center rounded-pill px-3 tracking-[0.14em] text-gold-bright uppercase type-badge inset-ring inset-ring-gold/70 max-sm:hidden">
            {COPY.pill}
          </span>
          <span className="text-text-soft type-meta max-lg:hidden">
            {player.nickname} · {COPY.admin}
          </span>
          <Link
            to={PATHS.home}
            className="inline-flex items-center gap-1 text-gold-bright no-underline type-meta-strong hover:underline"
          >
            <Icon name="indietro" size={14} />
            {COPY.backToGame}
          </Link>
        </div>
      </DesktopBarFrame>
      {/* Su telefono le voci non stanno nella barra: vanno in una riga sotto */}
      <div className="px-4 pt-[calc(var(--shell-top)+1rem)] md:hidden">
        <PageTabs label="Backoffice" tabs={[...TABS]} />
      </div>
      <PageErrorBoundary>
        <Suspense fallback={<PageLoading />}>
          <Outlet />
        </Suspense>
      </PageErrorBoundary>
    </div>
  )
}
