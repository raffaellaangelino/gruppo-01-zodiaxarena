import { useLocation } from 'react-router'
import { PATHS } from '@/app/paths'
import { AUTH_ENABLED } from '@/config/env'
import { useAuth } from '@/features/auth/useAuth'
import keyartUrl from '@/assets/images/keyart-home.webp'
import mobileKeyartUrl from '@/assets/images/keyart-home-mobile.webp'

import { MEDIA } from '@/config/breakpoints'
import { useMediaQuery } from '@/hooks/useMediaQuery'

/**
 * Sfondo della Home: la key art del Trono Vuoto (D-021) con il velo che rende leggibile la scena.
 * Cambia solo con espansioni e grandi aggiornamenti.
 */
export function HomeBackdrop() {
  const { pathname } = useLocation()
  const { isAuthenticated } = useAuth()
  const desktop = useMediaQuery(MEDIA.desktop)
  if (pathname !== PATHS.home || (AUTH_ENABLED && !isAuthenticated)) return null

  return desktop ? (
    <div aria-hidden="true" className="pointer-events-none fixed inset-0 overflow-hidden">
      <img
        src={keyartUrl}
        alt=""
        fetchPriority="high"
        className="size-full object-cover"
        style={{ objectPosition: '50% 30%' }}
      />
      <div className="absolute inset-0 bg-(image:--za-scene-veil-home)" />
    </div>
  ) : (
    <div
      aria-hidden="true"
      className="pointer-events-none absolute inset-x-0 top-0 h-140 overflow-hidden"
    >
      <picture>
        <source media="(width <= 40rem)" srcSet={mobileKeyartUrl} />
        <img
          src={keyartUrl}
          alt=""
          fetchPriority="high"
          className="h-135 w-full object-cover"
          style={{ objectPosition: '50% 0' }}
        />
      </picture>
      <div className="absolute inset-0 bg-(image:--za-scene-veil-home-m)" />
    </div>
  )
}
