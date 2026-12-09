import { CreditsLink, NotificationsLink, ProfileLink } from '@/app/shell/PlayerLinks'
import { MobileBarFrame } from '@/app/shell/BarFrame'
import type { PlayerSummary } from '@/features/player/types'
import { useScrolled } from '@/hooks/useScrolled'

/** Proprietà di {@link MobileHeader}. */
export interface MobileHeaderProps {
  player: PlayerSummary
}

/**
 * Intestazione mobile (FOUNDATIONS §6b-ter): specchio della barra desktop, alta 56 più l'area
 * sicura. Logo a sinistra; a destra i crediti nella capsula, la campanella e l'avatar. In cima alla
 * pagina è spoglia, senza fondo (rev. 07/12, richiesta dell'utente): fondo e filo d'oro compaiono
 * appena la pagina scorre e il contenuto le passa sotto.
 */
export function MobileHeader({ player }: MobileHeaderProps) {
  const scrolled = useScrolled()
  return (
    <MobileBarFrame bare={!scrolled}>
      <div className="flex items-center gap-2.5">
        <CreditsLink player={player} density="mobile" />
        <NotificationsLink player={player} density="mobile" />
        <ProfileLink player={player} density="mobile" />
      </div>
    </MobileBarFrame>
  )
}
