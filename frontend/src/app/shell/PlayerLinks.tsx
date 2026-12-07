import { useEffect, useId, useRef, useState, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link, NavLink } from 'react-router'
import { PATHS } from '@/app/paths'
import { ElementEmblem } from '@/components/game/ElementEmblem'
import { Icon } from '@/components/ui/Icon'
import { Medallion } from '@/components/ui/Medallion'
import { TilePanel } from '@/components/panels/TilePanel'
import { GOD_LABELS } from '@/domain/labels'
import { useAuth } from '@/features/auth/useAuth'
import { BACKOFFICE_COPY } from '@/features/backoffice/messages'
import { useIsAdmin } from '@/features/backoffice/useIsAdmin'
import { friendRequestsQuery } from '@/features/friends/queries'
import { NotificationsBell } from '@/features/notifications/components/NotificationsBell'
import type { PlayerSummary } from '@/features/player/types'
import { CreditAmount } from '@/components/ui/CreditAmount'
import { usePresence } from '@/hooks/usePresence'

/** Misura dei collegamenti: barra desktop o intestazione mobile. */
type Density = 'desktop' | 'mobile'

/** Proprietà comuni ai collegamenti del giocatore. */
interface PlayerLinkProps {
  player: PlayerSummary
  density: Density
}

/**
 * Crediti con la moneta: portano al Negozio. Su desktop discreti; su telefono (rev. 07/12) in una
 * capsula, come la valuta nei giochi mobile, così si legge come risorsa e come pulsante.
 */
export function CreditsLink({ player, density }: PlayerLinkProps) {
  const desktop = density === 'desktop'
  return (
    <Link
      to={PATHS.shop}
      aria-label={`${player.credits} crediti, vai al negozio`}
      className={`hit-area relative inline-flex items-center text-text-warm ${desktop ? 'gap-2' : 'h-9 gap-1 rounded-pill bg-bg-deep/70 pr-3 pl-2 inset-ring inset-ring-gold/40'}`}
    >
      {/* Nella capsula la moneta e il numero salgono di 3 px: allineati alla linea di base
          finirebbero sotto il centro (misurato: 3 px) */}
      <CreditAmount
        amount={player.credits}
        size="s"
        label={false}
        tone="inherit"
        className={desktop ? '' : '-translate-y-[3px]'}
      />
    </Link>
  )
}

/** Avatar con lo stemma della Fazione; su desktop anche nome e Fazione. Apre il menu giocatore. */
export function ProfileLink({ player, density }: PlayerLinkProps) {
  const desktop = density === 'desktop'
  const label = player.faction
    ? `Profilo di ${player.nickname}, Fazione ${GOD_LABELS[player.faction.god].name}`
    : `Profilo di ${player.nickname}`
  const [isOpen, setIsOpen] = useState(false)
  const pop = usePresence(isOpen)
  const rootRef = useRef<HTMLDivElement>(null)
  const triggerRef = useRef<HTMLButtonElement>(null)
  const menuId = useId()
  const { logout } = useAuth()
  const isAdmin = useIsAdmin()
  const friendRequests = useQuery(friendRequestsQuery('RECEIVED')).data?.length ?? 0
  const avatar = (
    <Medallion size={desktop ? 32 : 34} variant="avatar" className={desktop ? 'm-1' : ''}>
      {player.faction ? (
        <ElementEmblem element={player.faction.element} size={desktop ? 28 : 29} />
      ) : (
        <Icon name="profilo" size={20} className="text-gold-bright" />
      )}
    </Medallion>
  )

  useEffect(() => {
    if (!isOpen) return

    function handlePointerDown(event: PointerEvent) {
      if (event.target instanceof Node && !rootRef.current?.contains(event.target)) {
        setIsOpen(false)
      }
    }

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        setIsOpen(false)
        triggerRef.current?.focus()
      }
    }

    document.addEventListener('pointerdown', handlePointerDown)
    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('pointerdown', handlePointerDown)
      document.removeEventListener('keydown', handleKeyDown)
    }
  }, [isOpen])

  function closeMenu() {
    setIsOpen(false)
  }

  return (
    <div
      ref={rootRef}
      className={`profile-menu ${desktop ? 'profile-menu--desktop' : 'profile-menu--mobile'}`}
    >
      <button
        ref={triggerRef}
        type="button"
        aria-label={label}
        aria-expanded={isOpen}
        aria-controls={menuId}
        className="profile-menu__trigger hit-area"
        onClick={() => setIsOpen((open) => !open)}
      >
        {avatar}
        {desktop && (
          <span aria-hidden="true" className="flex flex-col">
            <span className="type-body-strong">{player.nickname}</span>
            {player.faction && (
              <span className="type-label text-gold">
                Fazione {GOD_LABELS[player.faction.god].name}
              </span>
            )}
          </span>
        )}
      </button>

      {pop.mounted && (
        <TilePanel
          solid
          as="div"
          className={`profile-menu__panel origin-top-right ${pop.closing ? 'pointer-events-none motion-safe:animate-pop-out' : 'motion-safe:animate-pop-in'}`}
        >
          <nav id={menuId} aria-label="Menu del giocatore" className="profile-menu__content">
            {/* Tavola Profilo-Menu: chi sei e cosa fai, poi aiuto e preferenze, poi l'uscita */}
            <div className="profile-menu__section">
              <ProfileMenuLink to={PATHS.profile} icon="profilo" onNavigate={closeMenu}>
                Profilo
              </ProfileMenuLink>
              <ProfileMenuLink
                to={PATHS.friends}
                icon="gruppo"
                onNavigate={closeMenu}
                detail={
                  friendRequests > 0
                    ? `${friendRequests} ${friendRequests === 1 ? 'richiesta' : 'richieste'}`
                    : undefined
                }
              >
                Amici
              </ProfileMenuLink>
              <ProfileMenuLink
                to={PATHS.faction}
                icon="fazione"
                onNavigate={closeMenu}
                detail={player.faction ? GOD_LABELS[player.faction.god].name : undefined}
              >
                Fazione
              </ProfileMenuLink>
              <ProfileMenuLink to={PATHS.missions} icon="missione" onNavigate={closeMenu}>
                Missioni
              </ProfileMenuLink>
            </div>
            <div className="profile-menu__divider" />
            <div className="profile-menu__section">
              <ProfileMenuLink
                to={PATHS.guide}
                icon="aiuto"
                onNavigate={closeMenu}
                detail="Regole e FAQ"
              >
                Guida
              </ProfileMenuLink>
              <ProfileMenuLink to={PATHS.settings} icon="impostazioni" onNavigate={closeMenu}>
                Impostazioni
              </ProfileMenuLink>
            </div>
            {/* Solo per gli admin (D-031): l'area di gestione di carte e pacchetti */}
            {isAdmin && (
              <>
                <div className="profile-menu__divider" />
                <div className="profile-menu__section">
                  <ProfileMenuLink
                    to={PATHS.backoffice}
                    icon="carta"
                    onNavigate={closeMenu}
                    detail={BACKOFFICE_COPY.menuDetail}
                  >
                    {BACKOFFICE_COPY.menu}
                  </ProfileMenuLink>
                </div>
              </>
            )}
            <div className="profile-menu__divider" />
            <button
              type="button"
              className="profile-menu__item profile-menu__logout"
              onClick={() => {
                closeMenu()
                logout()
              }}
            >
              <Icon name="esci" size={18} />
              <span>Esci</span>
            </button>
          </nav>
        </TilePanel>
      )}
    </div>
  )
}

function ProfileMenuLink({
  to,
  icon,
  onNavigate,
  detail,
  children,
}: {
  to: string
  icon: 'profilo' | 'gruppo' | 'missione' | 'fazione' | 'aiuto' | 'impostazioni' | 'carta'
  onNavigate: () => void
  detail?: string
  children: ReactNode
}) {
  return (
    <NavLink to={to} onClick={onNavigate} className="profile-menu__item">
      {({ isActive }) => (
        <>
          <Icon name={icon} size={18} active={isActive} />
          <span>{children}</span>
          {detail && <span className="profile-menu__detail">{detail}</span>}
        </>
      )}
    </NavLink>
  )
}
/**
 * Campanella delle notifiche: apre il pannello sopra la pagina in cui sei (non cambia pagina) e
 * conta le notifiche non lette.
 */
export function NotificationsLink({ player, density }: PlayerLinkProps) {
  return <NotificationsBell playerId={player.id} density={density} />
}
