import { Suspense, type CSSProperties } from 'react'
import { matchPath, Navigate, Outlet, useLocation } from 'react-router'
import { PATHS } from '@/app/paths'
import { PageErrorBoundary } from '@/app/PageErrorBoundary'
import { PageLoading } from '@/app/PageLoading'
import { DesktopBarFrame } from '@/app/shell/BarFrame'
import { ElementEmblem } from '@/components/game/ElementEmblem'
import { GoldClasp } from '@/components/ornaments/GoldClasp'
import { Icon, type IconName } from '@/components/ui/Icon'
import '@/app/shell/navigation.css'
import { Medallion } from '@/components/ui/Medallion'
import { GuardedLink, UnsavedGuardProvider } from '@/features/backoffice/components/UnsavedGuard'
import { BACKOFFICE_COPY as COPY } from '@/features/backoffice/messages'
import { useIsAdmin } from '@/features/backoffice/useIsAdmin'
import { usePlayerSummary } from '@/features/player/queries'

/** Una voce del menu: la sezione e le pagine che le appartengono (per accenderla). */
interface NavItem {
  to: string
  label: string
  icon: IconName
  /** Percorsi che accendono la voce, oltre a `to`. */
  also?: string[]
  /** Nella barra in basso del telefono, se il nome intero non ci sta. */
  short?: string
}

/** Il menu del backoffice, per gruppi (come i pannelli admin classici). */
const NAV: { group: string; items: NavItem[] }[] = [
  {
    group: COPY.groups.catalog,
    items: [
      {
        to: PATHS.backoffice,
        label: COPY.tabs.cards,
        icon: 'carta',
        also: [PATHS.backofficeCard, PATHS.backofficeNewCard],
      },
      { to: PATHS.backofficeAscendants, label: COPY.tabs.ascendants, icon: 'ascendente' },
    ],
  },
  {
    group: COPY.groups.shop,
    items: [
      {
        to: PATHS.backofficePacks,
        label: COPY.tabs.packs,
        icon: 'pacchetto',
        also: [PATHS.backofficePack, PATHS.backofficeNewPack],
      },
    ],
  },
  {
    group: COPY.groups.game,
    items: [
      {
        to: PATHS.backofficeMissions,
        label: COPY.tabs.missions,
        icon: 'missione',
        also: [PATHS.backofficeMission, PATHS.backofficeNewMission],
      },
    ],
  },
  {
    group: COPY.groups.access,
    items: [
      {
        to: PATHS.backofficeAdmins,
        label: COPY.tabs.admins,
        short: COPY.tabs.adminsShort,
        icon: 'profilo',
      },
    ],
  },
]

/** Lo spazio della barra in alto: una sola, alta 64, a ogni larghezza. In basso, sotto i 1024 px,
 * la barra delle voci (64 più l'area sicura); da lì in su il menu è a sinistra. */
const SHELL_SPACE = { '--shell-top': 'var(--za-bar-h)' } as CSSProperties

/** La voce è accesa sulla sua pagina e sulle pagine che le appartengono. */
function useIsActive(): (item: NavItem) => boolean {
  const { pathname } = useLocation()
  return (item) =>
    [item.to, ...(item.also ?? [])].some((path) => matchPath(path, pathname) !== null)
}

/**
 * Guscio del backoffice (D-031, rivisto il 06/12): barra in alto con logo, pillola BACKOFFICE e chi
 * sei (medaglione, nome, «Amministratore»); a sinistra il menu fisso per gruppi (Catalogo, Negozio,
 * Gioco, Accesso) con «Torna al gioco» in fondo, separato; a destra la pagina. Sotto i 1024 px il menu diventa una riga di voci che scorre sotto la barra.
 * Sfondo piatto: è uno strumento. Chi non è admin torna alla Home (il backend risponde comunque 404).
 * Le modifiche non salvate sono protette (`UnsavedGuardProvider`).
 */
export function BackofficeShell() {
  const isAdmin = useIsAdmin()
  if (!isAdmin) return <Navigate to={PATHS.home} replace />
  return (
    <UnsavedGuardProvider>
      <ShellLayout />
    </UnsavedGuardProvider>
  )
}

function ShellLayout() {
  const player = usePlayerSummary()
  const isActive = useIsActive()
  const items = NAV.flatMap((g) => g.items)

  return (
    <div
      className="min-h-dvh bg-bg-deep [--shell-bottom:calc(4rem+env(safe-area-inset-bottom))] lg:[--shell-bottom:0px]"
      style={SHELL_SPACE}
    >
      <DesktopBarFrame>
        <span className="ml-5 inline-flex h-7 items-center self-center rounded-pill px-3 tracking-[0.14em] text-gold-bright uppercase type-badge inset-ring inset-ring-gold/70">
          {COPY.pill}
        </span>
        <div className="ml-auto flex shrink-0 items-center gap-5 pl-4">
          {/* Chi sei, come nella barra del gioco: medaglione, nome e ruolo */}
          <span className="flex items-center gap-3 max-sm:hidden">
            <Medallion size={32} variant="avatar">
              {player.faction ? (
                <ElementEmblem element={player.faction.element} size={28} />
              ) : (
                <Icon name="profilo" size={18} className="text-gold-bright" />
              )}
            </Medallion>
            <span className="flex flex-col">
              <span className="text-text type-body-strong">{player.nickname}</span>
              <span className="type-label text-gold">{COPY.role}</span>
            </span>
          </span>
          {/* Su telefono e tablet il menu laterale non c'è: l'uscita sta qui */}
          <GuardedLink
            to={PATHS.home}
            className="hit-area relative inline-flex items-center gap-1.5 text-gold-bright no-underline type-meta-strong hover:underline lg:hidden"
          >
            <Icon name="home" size={16} />
            {COPY.backToGame}
          </GuardedLink>
        </div>
      </DesktopBarFrame>

      {/* Desktop: menu fisso a sinistra */}
      <nav
        aria-label={COPY.menuLabel}
        className="fixed top-(--shell-top) bottom-0 left-0 z-30 hidden w-60 flex-col overflow-y-auto border-r border-line-soft bg-bg-deep/80 px-3 pt-6 pb-4 lg:flex"
      >
        {NAV.map(({ group, items: groupItems }) => (
          <div key={group} className="mb-6">
            <p className="mb-2 px-3 type-label text-text-muted uppercase">{group}</p>
            <ul className="flex flex-col gap-0.5">
              {groupItems.map((item) => {
                const active = isActive(item)
                return (
                  <li key={item.to}>
                    <GuardedLink
                      to={item.to}
                      aria-current={active ? 'page' : undefined}
                      className={`relative flex h-10 items-center gap-3 rounded-control px-3 no-underline transition-colors type-body-strong ${
                        active
                          ? 'bg-surface-3/70 text-gold-bright'
                          : 'text-text-soft hover:bg-surface-3/35 hover:text-text'
                      }`}
                    >
                      {active && (
                        <span
                          aria-hidden="true"
                          className="absolute top-2 bottom-2 left-0 w-0.5 rounded-full bg-gold-bright"
                        />
                      )}
                      <Icon name={item.icon} size={18} className={active ? '' : 'text-gold'} />
                      {item.label}
                    </GuardedLink>
                  </li>
                )
              })}
            </ul>
          </div>
        ))}
        {/* L'uscita dal backoffice, in fondo e separata dalle sezioni */}
        <div className="mt-auto border-t border-line-soft pt-4">
          <GuardedLink
            to={PATHS.home}
            className="flex h-10 items-center gap-3 rounded-control px-3 text-text-soft no-underline transition-colors type-body-strong hover:bg-surface-3/35 hover:text-text"
          >
            <Icon name="home" size={18} className="text-gold" />
            {COPY.backToGame}
          </GuardedLink>
        </div>
      </nav>

      {/* Telefono e tablet (rev. 07/12, richiesta dell'utente): le voci in una barra in basso, come
          la barra del gioco: icona, etichetta, fermaglio sulla voce accesa */}
      <nav aria-label={COPY.menuLabel} className="fixed inset-x-0 bottom-0 z-40 pb-safe lg:hidden">
        <div
          aria-hidden="true"
          className="absolute inset-0 bg-(image:--za-bar-fill-m) backdrop-blur-glass"
        />
        <span
          aria-hidden="true"
          className="absolute inset-x-0 top-0 h-0.5 bg-(image:--za-gold-line-h)"
        />
        <span aria-hidden="true" className="absolute inset-x-0 top-1.5 h-px bg-edge-thin" />
        <div className="relative flex px-1">
          {items.map((item) => {
            const active = isActive(item)
            return (
              <GuardedLink
                key={item.to}
                to={item.to}
                aria-label={item.label}
                aria-current={active ? 'page' : undefined}
                className="tab-item"
              >
                <Icon name={item.icon} size={24} active={active} />
                {item.short ?? item.label}
                {active && <GoldClasp className="tab-item__clasp" />}
              </GuardedLink>
            )
          })}
        </div>
      </nav>

      <div className="pt-[calc(var(--shell-top)+0.75rem)] pb-(--shell-bottom) lg:pt-0 lg:pl-60">
        <PageErrorBoundary>
          <Suspense fallback={<PageLoading />}>
            <Outlet />
          </Suspense>
        </PageErrorBoundary>
      </div>
    </div>
  )
}
