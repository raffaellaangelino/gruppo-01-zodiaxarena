import type { ReactNode } from 'react'
import { useNavigate } from 'react-router'
import { PATHS } from '@/app/paths'
import { Icon } from '@/components/ui/Icon'
import keyartUrl from '@/assets/images/keyart-home.webp'
import { Logo } from '@/components/brand/Logo'
import { GoldClasp } from '@/components/ornaments/GoldClasp'

/** Inquadratura della key art dietro la colonna (tavola Accedi: 70% 30%). */
const KEYART_POSITION = '70% 30%'

/** Proprietà di {@link AuthLayout}. */
export interface AuthLayoutProps {
  /** Contenuto della colonna, centrato in verticale sotto il logo. */
  children: ReactNode
  /**
   * Contenuto della scena, a destra della colonna, sopra la key art (es. il segno che appare
   * nella registrazione). Solo da tablet in su: su mobile la colonna occupa tutto lo schermo.
   */
  scene?: ReactNode
}

/**
 * Impaginazione di accesso e registrazione (FOUNDATIONS §6b-decies, tavole Accedi e Registrati):
 * la key art del Trono a tutto schermo, velata a sinistra, e una sola colonna laterale
 * in vetro con il logo al centro in alto. Il bordo destro della colonna è la barra di gioco
 * "girata": doppio filo d'oro con il fermaglio a metà altezza.
 *
 * Su mobile (tavola non ancora disegnata) la colonna occupa tutta la larghezza, il bordo e la
 * scena spariscono.
 *
 * In alto a sinistra «Indietro» (rev. 07/12, richiesta dell'utente: senza, da qui non si usciva):
 * torna alla pagina di prima, o alla landing se la pagina è stata aperta da un collegamento diretto.
 */
export function AuthLayout({ children, scene }: AuthLayoutProps) {
  const navigate = useNavigate()
  const back = () => {
    // React Router numera le voci della cronologia: idx 0 = si è entrati qui direttamente
    const canGoBack = ((window.history.state as { idx?: number } | null)?.idx ?? 0) > 0
    if (canGoBack) navigate(-1)
    else navigate(PATHS.home)
  }
  return (
    <div className="relative min-h-dvh bg-scene-base">
      <img
        src={keyartUrl}
        alt=""
        aria-hidden="true"
        fetchPriority="high"
        className="fixed inset-0 size-full object-cover"
        style={{ objectPosition: KEYART_POSITION }}
      />
      <div aria-hidden="true" className="fixed inset-0 bg-(image:--za-scene-veil-auth)" />
      {scene && (
        <div className="fixed inset-y-0 right-0 left-(--za-column-w) hidden md:block">{scene}</div>
      )}

      <div className="relative flex min-h-dvh w-full flex-col bg-(image:--za-column-fill) px-4 py-10 backdrop-blur-glass md:w-(--za-column-w) md:px-14">
        <div className="relative flex items-center justify-center">
          <button
            type="button"
            onClick={back}
            className="hit-area absolute left-0 flex cursor-pointer items-center gap-1.5 border-0 bg-transparent p-0 text-gold-bright type-meta-strong hover:underline"
          >
            <Icon name="indietro" size={16} />
            Indietro
          </button>
          <Logo height={52} />
        </div>
        <div className="flex flex-1 flex-col justify-center py-10">{children}</div>

        <div aria-hidden="true" className="hidden md:block">
          <span className="absolute inset-y-0 -right-px w-0.5 bg-(image:--za-edge-gold)" />
          <span className="absolute inset-y-0 right-1.5 w-px bg-edge-thin" />
          <GoldClasp className="absolute top-1/2 right-0 translate-x-1/2 -translate-y-1/2" />
        </div>
      </div>
    </div>
  )
}
