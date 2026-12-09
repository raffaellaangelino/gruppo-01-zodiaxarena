import type { PlayerStats } from '@/features/player/profile'
import { PROFILE_COPY } from '@/features/player/messages'

const COPY = PROFILE_COPY.stats

/**
 * Le statistiche del profilo (tavole Profilo e Profilo-Pubblico): partite, vittorie, sconfitte,
 * pareggi e la percentuale di vittorie, in numeri grandi (Cinzel) con la parola sotto. Le
 * vittorie sono verdi, come l'esito nello Storico. Senza partite la percentuale è un trattino.
 */
export function ProfileStats({
  stats,
  className = '',
}: {
  stats: PlayerStats
  className?: string
}) {
  const rate = stats.played > 0 ? `${Math.round((stats.wins / stats.played) * 100)}%` : '—'
  const items = [
    { value: stats.played, label: COPY.played },
    { value: stats.wins, label: COPY.wins, tone: 'text-success' },
    { value: stats.losses, label: COPY.losses },
    { value: stats.draws, label: COPY.draws(stats.draws) },
    { value: rate, label: COPY.rate },
  ]
  // Telefono: i cinque numeri su una riga sola (prima la percentuale andava a capo da sola)
  return (
    <dl
      aria-label={COPY.label}
      className={`grid grid-cols-5 gap-x-3 sm:flex sm:flex-wrap sm:gap-x-12 sm:gap-y-3 ${className}`}
    >
      {items.map((item) => (
        <div key={item.label} className="flex flex-col-reverse justify-end gap-1 sm:gap-0">
          <dt className="text-text-soft type-caption sm:type-meta">{item.label}</dt>
          <dd
            className={`m-0 font-display text-[1.625rem] leading-none font-bold tabular-nums sm:text-[2rem] [@media(max-height:50rem)]:text-[1.625rem] ${item.tone ?? 'text-text'}`}
          >
            {item.value}
          </dd>
        </div>
      ))}
    </dl>
  )
}
