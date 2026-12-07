import { useEffect, useRef, useState } from 'react'
import { useQuery, useSuspenseQuery } from '@tanstack/react-query'
import { PageHeader } from '@/components/layout/PageHeader'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { TilePanel } from '@/components/panels/TilePanel'
import { useToast } from '@/components/overlay/toast'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import type { GodCode } from '@/domain/game'
import { GOD_LABELS } from '@/domain/labels'
import { GOD_ELEMENT } from '@/domain/rules'
import { GodPanel } from '@/features/onboarding/components/GodPanel'
import type { FactionInfo, MyFaction } from '@/features/player/faction'
import { useChangeFaction } from '@/features/player/hooks/useChangeFaction'
import { FACTION_COPY as COPY } from '@/features/player/messages'
import { homeSummaryQuery } from '@/features/home/queries'
import { factionsQuery, myFactionQuery, usePlayerSummary } from '@/features/player/queries'
import { useMyDeck } from '@/features/decks/queries'
import { ApiError } from '@/lib/http'
import { calendarDaysUntil, parseApiDate } from '@/lib/dates'

/** I quattro Dei, nell'ordine della tavola. */
const GODS: GodCode[] = ['EFESTO', 'POSEIDONE', 'DEMETRA', 'ERA']

const HOUR_MS = 60 * 60 * 1000

/**
 * Quanto resta della finestra aperta (72 ore): nell'ultimo giorno in ore, prima in giorni
 * arrotondati ("altri 2 giorni" anche se mancano 2 giorni e 10 minuti).
 */
function timeLeft(closesAt: string): string {
  const ms = parseApiDate(closesAt) - Date.now()
  return ms < 24 * HOUR_MS
    ? COPY.hoursLeft(Math.max(1, Math.ceil(ms / HOUR_MS)))
    : COPY.daysLeft(Math.max(1, Math.round(ms / (24 * HOUR_MS))))
}

/**
 * Fazione (X06, tavole Fazione e Fazione-Chiusa): i quattro Dei con ritratto, regno, segni e
 * potere, la tua Fazione accesa e, sotto ogni Dio, quante creature del tuo Cielo ne
 * riceverebbero il potere. Le date della luna piena vengono dal backend (§11.2).
 *
 * - Finestra aperta: tocchi un Dio, si accende ("Scelta") e in basso compare cosa cambia in ogni
 *   tuo Cielo (chi perde e chi guadagna il bonus, con i valori di `/api/factions`), l'avviso che
 *   fino alla prossima luna piena non si cambia più (D-015: le sfide già inviate restano con il
 *   Dio di prima), "Resta con…" e "Scegli…".
 * - Finestra chiusa, o Fazione già cambiata in questa luna piena: i Dei si guardano ma non si
 *   scelgono, e la testata dice quando si potrà.
 */
export function FactionPage() {
  const player = usePlayerSummary()
  const state = useSuspenseQuery(myFactionQuery).data
  const factions = useQuery(factionsQuery).data ?? []
  const nextFullMoon = useQuery(homeSummaryQuery).data?.fullMoon?.nextAt ?? null
  const { deck } = useMyDeck()
  const [selected, setSelected] = useState<GodCode | null>(null)

  const current = state.current?.god ?? player.faction?.god ?? null
  const canChange = state.window.open && !state.changedThisCycle && current !== null
  const creatures = deck?.cards.filter((c) => c.type === 'CREATURE') ?? []
  const inSky = (god: GodCode) => creatures.filter((c) => c.element === GOD_ELEMENT[god]).length
  const choice = canChange && selected && selected !== current ? selected : null

  // Telefono: i Dei scorrono di lato come i pacchetti del Negozio; all'apertura al centro c'è il
  // tuo, e i rombi sotto dicono quale stai guardando
  const rail = useRef<HTMLUListElement>(null)
  const [shown, setShown] = useState(() => Math.max(0, GODS.indexOf(current ?? 'EFESTO')))
  useEffect(() => {
    const el = rail.current?.children[shown] as HTMLElement | undefined
    if (el && rail.current && rail.current.scrollWidth > rail.current.clientWidth)
      rail.current.scrollLeft = el.offsetLeft - (rail.current.clientWidth - el.offsetWidth) / 2
    // solo all'apertura
    // oxlint-disable-next-line react-hooks/exhaustive-deps
  }, [])
  const onRailScroll = () => {
    const el = rail.current
    const first = el?.firstElementChild as HTMLElement | null
    if (!el || !first) return
    setShown(
      Math.min(GODS.length - 1, Math.max(0, Math.round(el.scrollLeft / (first.offsetWidth + 12)))),
    )
  }

  return (
    <main className="mx-auto flex min-h-dvh w-full max-w-[90rem] flex-col px-4 pt-(--shell-top) pb-[calc(var(--shell-bottom)+2rem)] xl:px-8">
      <title>Fazione · Zodiax Arena</title>
      <PorticoBackdrop />
      <PageHeader
        title={COPY.title}
        aside={<p className="text-text-soft type-meta">{COPY.hint}</p>}
      >
        <StatusLine state={state} canChange={canChange} nextFullMoon={nextFullMoon} />
      </PageHeader>

      <ul
        ref={rail}
        onScroll={onRailScroll}
        className="mt-6 grid gap-6 max-md:-mx-4 max-md:flex max-md:snap-x max-md:snap-mandatory max-md:[scrollbar-width:none] max-md:gap-3 max-md:overflow-x-auto max-md:px-[8%] max-md:pt-1 md:grid-cols-2 xl:grid-cols-4 max-md:[&::-webkit-scrollbar]:hidden"
      >
        {GODS.map((god) => {
          const mine = current === god
          const picked = choice === god
          const n = inSky(god)
          const selectable = canChange && !mine
          return (
            <li
              key={god}
              className={`relative flex flex-col max-md:w-[84%] max-md:shrink-0 max-md:snap-center ${mine || picked || selectable ? '' : 'opacity-75'}`}
            >
              {(mine || picked) && (
                // Il segno sta dentro il ritratto, lontano dalla cornice
                <span
                  className={`absolute top-5 left-5 z-10 rounded-pill px-2.5 py-0.5 tracking-[0.08em] uppercase type-badge ${
                    picked
                      ? 'bg-(image:--za-btn-gold) text-bg'
                      : 'bg-bg-deep/85 text-gold-bright inset-ring inset-ring-gold'
                  }`}
                >
                  {picked ? COPY.chosen : COPY.yours}
                </span>
              )}
              <GodPanel
                god={god}
                headingLevel="h2"
                compactWhenShort
                className={`h-full ${mine && !choice ? 'tile-panel--glow' : ''} ${picked ? 'tile-panel--glow' : ''}`}
                footer={
                  <span className="text-text-soft type-meta">
                    Nel tuo Cielo:{' '}
                    <b className="text-text">
                      {n} {n === 1 ? 'creatura' : 'creature'}
                    </b>
                  </span>
                }
              />
              {selectable && (
                // Tutta la Tessera sceglie il Dio: il pulsante la copre senza cambiarne l'aspetto
                <button
                  type="button"
                  aria-pressed={picked}
                  aria-label={COPY.chooseLabel(GOD_LABELS[god].name)}
                  onClick={() => setSelected(picked ? null : god)}
                  className="absolute inset-0 z-20 cursor-pointer rounded-[inherit] border-0 bg-transparent p-0 focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-gold-bright"
                />
              )}
            </li>
          )
        })}
      </ul>

      <div aria-hidden="true" className="mt-4 flex justify-center gap-3 md:hidden">
        {GODS.map((god, i) => (
          <span
            key={god}
            className={`size-2 rotate-45 border border-gold transition-colors ${i === shown ? 'bg-gold-bright' : ''}`}
          />
        ))}
      </div>

      {/* La barra della scelta sta in fondo, sotto i Dei */}
      <div className="flex-1" />
      {choice && current && (
        <ChangeBar
          key={choice}
          current={current}
          choice={choice}
          state={state}
          factions={factions}
          onCancel={() => setSelected(null)}
        />
      )}
    </main>
  )
}

/** La riga sotto il titolo: quanto resta della luna piena, o quando arriva la prossima. */
function StatusLine({
  state,
  canChange,
  nextFullMoon,
}: {
  state: MyFaction
  canChange: boolean
  /** La prossima luna piena (Home), per chi ha già cambiato. */
  nextFullMoon: string | null
}) {
  if (canChange) {
    const s = COPY.open(timeLeft(state.window.closesAt))
    return (
      <p className="flex items-center gap-2 text-text type-body">
        <Icon name="luna-piena" size={18} className="shrink-0 text-gold-bright" />
        <span>
          <b>{s.lead}</b> {s.text} <b>{s.left}</b>
        </span>
      </p>
    )
  }
  // Chiusa: la prossima luna piena è quando si apre la finestra. Già cambiata a finestra aperta:
  // è quella dopo, che dà la Home (`fullMoon.nextAt`, anche a finestra aperta)
  if (state.window.open) {
    const s = COPY.changed(nextFullMoon ? calendarDaysUntil(nextFullMoon) : null)
    return (
      <p className="flex items-center gap-2 text-text type-body">
        <Icon name="luna-piena" size={18} className="shrink-0 text-text-muted" />
        <span>
          {s.text} {s.left && <b>{s.left}</b>}
        </span>
      </p>
    )
  }
  const s = COPY.closed(calendarDaysUntil(state.window.opensAt))
  return (
    <p className="flex items-center gap-2 text-text type-body">
      <Icon name="luna-piena" size={18} className="shrink-0 text-text-muted" />
      <span>
        {s.text} <b>{s.left}</b>
      </span>
    </p>
  )
}

/**
 * La barra in fondo (tavola Fazione): cosa cambia in ogni tuo Cielo se scegli quel Dio, l'avviso
 * e i due pulsanti.
 */
function ChangeBar({
  current,
  choice,
  state,
  factions,
  onCancel,
}: {
  current: GodCode
  choice: GodCode
  state: MyFaction
  factions: FactionInfo[]
  onCancel: () => void
}) {
  const toast = useToast()
  const change = useChangeFaction()
  // Su telefono la barra sta sotto le quattro Tessere: appena scegli, la pagina ci arriva
  const panel = useRef<HTMLDivElement>(null)
  useEffect(() => {
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    panel.current?.scrollIntoView({ block: 'nearest', behavior: reduce ? 'auto' : 'smooth' })
  }, [])
  const info = (god: GodCode) => factions.find((f) => f.god === god)
  const bonus = (god: GodCode) => {
    const f = info(god)
    return f ? COPY.bonus(f.atkBonus, f.defBonus) : ''
  }
  // Errore di rete o del server: resta nella barra. I 409 cambiano lo stato (vedi `confirm`)
  const failed =
    change.isError && !(change.error instanceof ApiError && change.error.status === 409)

  const confirm = () =>
    change.mutate(choice, {
      onSuccess: () => {
        toast({ tone: 'success', title: COPY.done(GOD_LABELS[choice].name), text: COPY.doneText })
        onCancel()
      },
      onError: (error) => {
        // Finestra chiusa o Fazione già cambiata: la pagina si ricarica e la barra sparisce,
        // quindi il motivo va in un avviso che resta in vista
        if (error instanceof ApiError && error.status === 409) {
          const code =
            error.code === 'FACTION_ALREADY_CHANGED'
              ? 'FACTION_ALREADY_CHANGED'
              : 'FACTION_WINDOW_CLOSED'
          toast({ tone: 'info', title: COPY.errors[code] })
          onCancel()
        }
      },
    })

  return (
    <div ref={panel} className="mt-6 scroll-mb-[calc(var(--shell-bottom)+1rem)]">
      <TilePanel
        as="section"
        aria-label={COPY.impactTitle(GOD_LABELS[choice].name)}
        className="motion-safe:animate-enter"
      >
        <div className="flex flex-wrap items-center gap-x-8 gap-y-4 px-6 py-4">
          <div className="flex min-w-0 flex-1 flex-col gap-2">
            <h2 className="type-eyebrow tracking-[0.12em] text-gold uppercase">
              {COPY.impactTitle(GOD_LABELS[choice].name)}
            </h2>
            <ul className="flex flex-col gap-1">
              {state.deckImpact.map((d) => {
                const lose = d.creatures[current] ?? 0
                const gain = d.creatures[choice] ?? 0
                return (
                  <li key={d.deckId} className="text-text type-body">
                    <b>{d.name}:</b>{' '}
                    {lose === 0 && gain === 0 ? (
                      <span className="text-text-soft">{COPY.noChange}</span>
                    ) : (
                      <>
                        {lose > 0 && (
                          <span>
                            {COPY.creatures(lose, GOD_ELEMENT[current])}{' '}
                            <b className="text-danger">
                              {COPY.lose(lose)} {bonus(current)}
                            </b>
                          </span>
                        )}
                        {lose > 0 && gain > 0 && <span className="text-text-muted"> · </span>}
                        {gain > 0 && (
                          <span>
                            {COPY.creatures(gain, GOD_ELEMENT[choice])}{' '}
                            <b className="text-success">
                              {COPY.gain(gain)} {bonus(choice)}
                            </b>
                          </span>
                        )}
                      </>
                    )}
                  </li>
                )
              })}
            </ul>
            <p className="text-text-muted type-meta">{COPY.warning(GOD_LABELS[current].name)}</p>
            {failed && <FormAlert>{COPY.errors.failed}</FormAlert>}
          </div>
          <div className="flex flex-wrap items-center gap-3 max-sm:w-full">
            <SecondaryButton onClick={onCancel} className="w-56 max-sm:w-full">
              {COPY.stay(GOD_LABELS[current].name)}
            </SecondaryButton>
            <GoldButton onClick={confirm} busy={change.isPending} className="w-56 max-sm:w-full">
              {COPY.choose(GOD_LABELS[choice].name)}
            </GoldButton>
          </div>
        </div>
      </TilePanel>
    </div>
  )
}
