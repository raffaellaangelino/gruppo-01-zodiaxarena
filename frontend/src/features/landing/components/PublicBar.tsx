import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { PATHS } from '@/app/paths'
import { DesktopBarFrame, MobileBarFrame } from '@/app/shell/BarFrame'
import { GoldLink } from '@/components/ui/GoldButton'
import { AUTH_ENABLED } from '@/config/env'
import { MEDIA } from '@/config/breakpoints'
import { LANDING_COPY } from '@/features/landing/messages'
import { useMediaQuery } from '@/hooks/useMediaQuery'

const COPY = LANDING_COPY.bar

/** Oltre questi pixel di scorrimento la barra prende il suo blocco. */
const SOLID_AFTER = 16

/** Vero quando la pagina è scorsa oltre {@link SOLID_AFTER}. */
function useScrolled() {
  const [scrolled, setScrolled] = useState(() => window.scrollY > SOLID_AFTER)
  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > SOLID_AFTER)
    onScroll()
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [])
  return scrolled
}

/** "Accedi": collegamento testuale, un gradino sotto il pulsante (Cinzel 13). */
const LOGIN_CLASS =
  'hit-area relative tracking-[0.14em] text-nav-ink uppercase no-underline type-button text-[0.8125rem]! transition-colors duration-(--za-dur-fast) hover:text-text'

/**
 * Barra delle pagine pubbliche (landing, Guida, Privacy): la stessa cornice della barra di gioco,
 * fissa in alto. In cima alla pagina è spoglia (logo e voci sull'ombra, l'illustrazione dell'hero
 * resta intera); appena si scorre si accendono vetro e doppio filo d'oro. Solo il logo (torna alla landing), "Accedi" e "Iscriviti": il resto del gioco si
 * scopre scorrendo la landing e, dopo l'iscrizione, dentro il gioco.
 */
export function PublicBar() {
  const isDesktop = useMediaQuery(MEDIA.desktop)
  const bare = !useScrolled()
  const actions = AUTH_ENABLED && (
    <div
      className={isDesktop ? 'mr-2.5 ml-auto flex items-center gap-6' : 'flex items-center gap-4'}
    >
      <Link to={PATHS.login} className={LOGIN_CLASS}>
        {COPY.login}
      </Link>
      {isDesktop && <span aria-hidden="true" className="h-7.5 w-px bg-divider-gold" />}
      <GoldLink size="s" to={PATHS.register}>
        {COPY.play}
      </GoldLink>
    </div>
  )
  return isDesktop ? (
    <DesktopBarFrame logoTo={PATHS.home} bare={bare}>
      {actions}
    </DesktopBarFrame>
  ) : (
    <MobileBarFrame logoTo={PATHS.home} bare={bare}>
      {actions}
    </MobileBarFrame>
  )
}
