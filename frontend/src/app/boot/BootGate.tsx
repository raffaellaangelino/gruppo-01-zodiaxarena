import { useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { useLocation } from 'react-router'
import { BootScreen } from '@/app/boot/BootScreen'
import { useBootPhase } from '@/app/boot/useBootPhase'
import { PATHS } from '@/app/paths'
import { homeSummaryQuery } from '@/features/home/queries'
import { playerSummaryQuery } from '@/features/player/queries'

/** Messaggio se il caricamento iniziale non riesce. */
const BOOT_ERROR = 'Non riusciamo a entrare nel gioco. Controlla la connessione e riprova.'

/** Proprietà di {@link BootGate}. */
export interface BootGateProps {
  children: ReactNode
}

/**
 * Carica il profilo richiesto dalla navigazione e dal controllo di onboarding. Ogni pagina
 * può poi richiedere i propri dati senza ritardare il resto dell’app.
 */
export function BootGate({ children }: BootGateProps) {
  const { pathname } = useLocation()
  const isHome = pathname === PATHS.home
  const player = useQuery(playerSummaryQuery)
  useQuery({ ...homeSummaryQuery, enabled: isHome })
  const phase = useBootPhase(player.data !== undefined)

  if (!player.data && player.isError) {
    return (
      <BootScreen
        plain={isHome}
        error={{ message: BOOT_ERROR, onRetry: () => void player.refetch() }}
      />
    )
  }
  if (phase === 'waiting') return null
  if (phase === 'loading') return <BootScreen plain={isHome} />
  return children
}
