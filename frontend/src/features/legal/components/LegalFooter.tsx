import { Fragment } from 'react'
import { Link } from 'react-router'
import { PATHS } from '@/app/paths'
import { Logo } from '@/components/brand/Logo'

/** Proprietà di {@link LegalFooter}. */
export interface LegalFooterProps {
  /** La pagina in cui si trova il piede, segnata come attiva. */
  current?: 'home' | 'rules' | 'privacy'
}

/** Le voci del piede: sempre le stesse, in ogni pagina pubblica. */
const LINKS = [
  { key: 'home', to: PATHS.home, label: 'Home' },
  { key: 'privacy', to: PATHS.privacy, label: 'Privacy' },
] as const

const LINK_CLASS = 'type-label tracking-[0.14em] uppercase no-underline'

/**
 * Piede delle pagine pubbliche (landing, Privacy): la chiusura della pagina, centrata. In alto il
 * doppio filo d'oro, specchio della barra; poi il logo, il motto, un filo, e in piccolo Home,
 * l'Informativa privacy (va letta prima di iscriversi, quindi resta raggiungibile da fuori) e il
 * copyright. Le voci sono le stesse ovunque: quella della pagina in cui sei resta al suo posto,
 * accesa e non cliccabile (un collegamento a sé stessa non porta da nessuna parte). Guida, FAQ e
 * il resto vivono dentro il gioco; pagine che non esistono ancora non si mostrano.
 */
export function LegalFooter({ current }: LegalFooterProps) {
  return (
    <footer className="relative z-1 flex-none bg-bg-deep/80 backdrop-blur-glass">
      <span
        aria-hidden="true"
        className="absolute inset-x-0 top-0 h-0.5 bg-(image:--za-edge-gold-h)"
      />
      <span aria-hidden="true" className="absolute inset-x-0 top-1.5 h-px bg-edge-thin" />
      <div className="mx-auto flex max-w-360 flex-col items-center gap-4 px-4 pt-12 pb-9 text-center xl:px-8">
        <Logo height={56} />
        <p className="text-text-muted type-lore">Gioca con il tuo segno. Il destino fa il resto.</p>
        <span aria-hidden="true" className="my-1 h-px w-24 bg-line" />
        <div className="flex flex-wrap items-center justify-center gap-x-5 gap-y-2 text-text-muted type-caption">
          {LINKS.map((link) => (
            <Fragment key={link.key}>
              {current === link.key ? (
                <span aria-current="page" className={`${LINK_CLASS} text-nav-ink-active`}>
                  {link.label}
                </span>
              ) : (
                <Link
                  to={link.to}
                  className={`${LINK_CLASS} text-nav-ink transition-colors duration-(--za-dur-fast) hover:text-text`}
                >
                  {link.label}
                </Link>
              )}
              <span aria-hidden="true" className="size-1 rotate-45 bg-gold/60" />
            </Fragment>
          ))}
          <p>© 2026 Zodiax Arena</p>
        </div>
      </div>
    </footer>
  )
}
