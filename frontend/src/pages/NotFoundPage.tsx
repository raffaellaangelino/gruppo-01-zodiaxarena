import { Link } from 'react-router'
import { PATHS } from '@/app/paths'
import { PageMeta } from '@/app/seo'
import logoUrl from '@/assets/images/logo.webp'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { GoldLink } from '@/components/ui/GoldButton'

/** Le stelle della costellazione (tavola Sistema-404): coordinate nel disegno 420 × 220. */
const STARS: [number, number, number][] = [
  [40, 170, 9],
  [125, 98, 9],
  [220, 127, 14],
  [390, 136, 9],
  [307, 194, 9],
]

/** Una stella a quattro punte, come nelle altre costellazioni del gioco. */
function Star({ x, y, r }: { x: number; y: number; r: number }) {
  const s = r * 0.85
  return (
    <g>
      <circle cx={x} cy={y} r={r + 8} fill="currentColor" opacity="0.12" />
      <path
        d={`M${x} ${y - s} L${x + s * 0.28} ${y - s * 0.28} L${x + s} ${y} L${x + s * 0.28} ${y + s * 0.28} L${x} ${y + s} L${x - s * 0.28} ${y + s * 0.28} L${x - s} ${y} L${x - s * 0.28} ${y - s * 0.28} Z`}
        fill="currentColor"
      />
    </g>
  )
}

/**
 * Pagina 404 (X09, tavola Sistema-404; FOUNDATIONS: «una sola costellazione, tre stati»): la
 * costellazione a cui manca una stella, al suo posto un anello con «?»; «Questa costellazione non
 * esiste», una riga che rassicura (carte e Cieli sono al loro posto) e solo «Torna alla Home»
 * (decisione dell'utente, 06/12: niente collegamento alla Guida).
 * Stesso portico delle altre pagine; il logo porta alla Home. Vale per chi ha fatto l'accesso e per
 * chi no: la Home pubblica è la landing.
 */
export function NotFoundPage() {
  const [a, b, c, d, e] = STARS
  return (
    <main className="relative flex min-h-dvh flex-col items-center px-4 pt-6 pb-10 text-center">
      <title>Pagina non trovata · Zodiax Arena</title>
      <PageMeta noindex />
      <PorticoBackdrop />
      <Link to={PATHS.home} aria-label="Zodiax Arena, torna alla Home" className="flex">
        <img src={logoUrl} alt="Zodiax Arena" width={112} height={52} />
      </Link>

      <div className="flex flex-1 flex-col items-center justify-center gap-4">
        <svg
          viewBox="0 0 420 220"
          className="w-[min(26rem,85vw)] text-gold-bright"
          aria-hidden="true"
          fill="none"
        >
          <ellipse cx="215" cy="135" rx="200" ry="95" fill="url(#alone404)" />
          <defs>
            <radialGradient id="alone404">
              <stop offset="0" stopColor="var(--za-gold)" stopOpacity="0.16" />
              <stop offset="1" stopColor="var(--za-gold)" stopOpacity="0" />
            </radialGradient>
          </defs>
          <g stroke="currentColor" strokeWidth="1.5" opacity="0.85">
            <line x1={a[0]} y1={a[1]} x2={b[0]} y2={b[1]} />
            <line x1={b[0]} y1={b[1]} x2={c[0]} y2={c[1]} />
            <line x1={d[0]} y1={d[1]} x2={e[0]} y2={e[1]} />
          </g>
          {/* La stella che manca: un anello tratteggiato con «?», unito con fili tratteggiati */}
          <g stroke="currentColor" strokeWidth="1.2" strokeDasharray="3 4" opacity="0.6">
            <line x1={c[0]} y1={c[1]} x2="300" y2="50" />
            <line x1="300" y1="50" x2={d[0]} y2={d[1]} />
            <circle cx="307" cy="44" r="17" fill="var(--za-bg-deep)" />
          </g>
          <text
            x="307"
            y="50"
            textAnchor="middle"
            fill="currentColor"
            opacity="0.75"
            className="font-display text-[16px] font-bold"
          >
            ?
          </text>
          {STARS.map(([x, y, r]) => (
            <Star key={`${x}-${y}`} x={x} y={y} r={r} />
          ))}
        </svg>

        <p className="type-eyebrow tracking-[0.14em] text-gold uppercase">Errore 404</p>
        <h1 className="text-text type-h1-m xl:type-h1">Questa costellazione non esiste</h1>
        <p className="max-w-lg text-text-soft type-body">
          La pagina che cerchi non c&apos;è o è stata spostata. Le tue carte e i tuoi Cieli sono al
          loro posto.
        </p>
        <GoldLink to={PATHS.home} className="mt-3 w-64">
          Torna alla Home
        </GoldLink>
      </div>
    </main>
  )
}
