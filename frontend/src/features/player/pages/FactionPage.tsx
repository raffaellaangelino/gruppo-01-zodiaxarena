import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { Icon } from '@/components/ui/Icon'
import type { GodCode } from '@/domain/game'
import { GOD_ELEMENT } from '@/domain/rules'
import { useMyDeck } from '@/features/decks/queries'
import { GodPanel } from '@/features/onboarding/components/GodPanel'
import { usePlayerSummary } from '@/features/player/queries'

/** I quattro Dei, nell'ordine della tavola. */
const GODS: GodCode[] = ['EFESTO', 'POSEIDONE', 'DEMETRA', 'ERA']

/**
 * Fazione (tavole Fazione e Fazione-Chiusa): i quattro Dei con il loro ritratto, il regno, i segni
 * e il potere (lo stesso pannello della scelta iniziale), la tua Fazione accesa con "La tua
 * Fazione" e, sotto ogni Dio, quante creature del tuo Cielo ne riceverebbero il potere.
 *
 * Il cambio di Fazione alla luna piena non c'è ancora nel backend (oggi si sceglie una volta sola,
 * e non sa quando cade la luna piena): la pagina lo dice senza inventare giorni, come la tavola
 * Fazione-Chiusa con la finestra chiusa.
 */
export function FactionPage() {
  const { faction } = usePlayerSummary()
  const { deck } = useMyDeck()
  const creatures = deck?.cards.filter((c) => c.type === 'CREATURE') ?? []
  const inSky = (god: GodCode) => creatures.filter((c) => c.element === GOD_ELEMENT[god]).length

  return (
    <main className="mx-auto w-full max-w-[90rem] px-4 pt-(--shell-top) pb-[calc(var(--shell-bottom)+2rem)] xl:px-8">
      <title>Fazione · Zodiax Arena</title>
      <PorticoBackdrop />
      <header className="flex flex-wrap items-end justify-between gap-x-8 gap-y-2 pt-6 xl:pt-8">
        <div className="flex flex-col gap-2">
          <h1 className="text-text type-h1-m xl:type-h1">Fazione</h1>
          <p className="flex items-center gap-2 text-text type-body">
            <Icon name="luna-piena" size={18} className="shrink-0 text-gold" />
            Il cambio di Fazione si apre con la luna piena.
          </p>
        </div>
        <p className="text-text-soft type-meta">
          Il Dio dà il suo potere alle creature del suo elemento nel tuo Cielo.
        </p>
      </header>

      <ul className="mt-6 grid gap-6 sm:grid-cols-2 xl:grid-cols-4">
        {GODS.map((god) => {
          const mine = faction?.god === god
          const n = inSky(god)
          return (
            <li key={god} className={`relative flex flex-col ${mine ? '' : 'opacity-75'}`}>
              {mine && (
                // Il segno della tua Fazione sta dentro il ritratto, lontano dalla cornice
                <span className="absolute top-5 left-5 z-10 rounded-pill bg-bg-deep/85 px-2.5 py-0.5 tracking-[0.08em] text-gold-bright uppercase type-badge inset-ring inset-ring-gold">
                  La tua Fazione
                </span>
              )}
              <GodPanel
                god={god}
                headingLevel="h2"
                className={`h-full ${mine ? '[filter:var(--za-glow-selected)]' : ''}`}
                footer={
                  <span className="text-text-soft type-meta">
                    Nel tuo Cielo:{' '}
                    <b className="text-text">
                      {n} {n === 1 ? 'creatura' : 'creature'}
                    </b>
                  </span>
                }
              />
            </li>
          )
        })}
      </ul>
    </main>
  )
}
