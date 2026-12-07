import { useState } from 'react'
import { MEDIA } from '@/config/breakpoints'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { newChallengePath } from '@/app/paths'
import { PageHeader } from '@/components/layout/PageHeader'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { TilePanel } from '@/components/panels/TilePanel'
import { Constellation } from '@/components/progress/Constellation'
import { CreditAmount } from '@/components/ui/CreditAmount'
import { GoldLink } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { LineTitle } from '@/components/ui/LineTitle'
import { ELEMENT_LABELS, SIGN_GLYPHS, SIGN_LABELS } from '@/domain/labels'
import { SIGN_ELEMENT, toSignCode } from '@/domain/rules'
import type { Mission, SpecialMission } from '@/features/missions/api'
import { NatalDeckPanel } from '@/features/missions/components/NatalDeckPanel'
import { ProgressLine } from '@/features/missions/components/ProgressLine'
import { lastDayLabel, MISSIONS_COPY as COPY, renewsLabel } from '@/features/missions/messages'
import { useMissions } from '@/features/missions/queries'

/**
 * Quando si rinnova un periodo: clessidra e testo, accanto al titolo. Su telefono resta solo il
 * tempo ("tra 23 ore", "lunedì"): la clessidra dice già che è un rinnovo e il titolo non va a capo.
 */
function Renews({ prefix, when }: { prefix: string; when: string }) {
  return (
    <span className="flex shrink-0 items-center gap-1.5 text-text-muted type-caption">
      <Icon name="scadenza" size={14} className="text-gold" />
      <span>
        <span className="max-sm:sr-only">{prefix} </span>
        {when}
      </span>
    </span>
  )
}

/** "Fatta": al posto della barra, quando la missione è completata. */
function Done() {
  return (
    <span className="flex items-center gap-1.5 text-success type-meta-strong">
      <Icon name="conferma" size={16} />
      {COPY.done}
    </span>
  )
}

/**
 * Una missione: titolo, avanzamento e crediti. Completata resta in lista, spenta, con "Fatta" al
 * posto della barra. Su telefono, e nei pannelli stretti (`stacked`), la barra va sotto il titolo.
 */
function MissionRow({ mission, stacked = false }: { mission: Mission; stacked?: boolean }) {
  const { title, progress, reward, completed } = mission
  const below = stacked ? 'col-start-1 row-start-2' : 'max-sm:col-start-1 max-sm:row-start-2'
  return (
    <li
      className={`relative grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-5 gap-y-2 border-t border-line-soft py-3 first:border-t-0 ${stacked ? '' : 'sm:grid-cols-[minmax(0,1fr)_minmax(9rem,13rem)_4.5rem]'}`}
    >
      <span
        className={`min-w-0 type-body-strong ${completed ? 'text-text-muted' : 'text-text'} ${stacked ? 'col-span-2' : ''}`}
      >
        {title}
      </span>
      <span className={below}>
        {completed ? <Done /> : <ProgressLine title={title} progress={progress} />}
      </span>
      <span className={`flex justify-end ${stacked ? 'row-start-2' : 'max-sm:row-span-2'}`}>
        <span className="sr-only">{COPY.rewardLabel(reward)}</span>
        <span aria-hidden="true">
          <CreditAmount
            amount={reward}
            size="s"
            label={false}
            sign="+"
            tone={completed ? 'muted' : 'gold'}
          />
        </span>
      </span>
    </li>
  )
}

/** La sfida speciale della settimana: obiettivo, elemento della stagione, crediti e Ascendente. */
function SpecialPanel({ special, now }: { special: SpecialMission; now: number }) {
  const sign = special.ascendantOfSeason ? toSignCode(special.ascendantOfSeason) : null
  return (
    <TilePanel aria-label={COPY.special} className="shrink-0">
      <div className="flex flex-col gap-3 px-6 pt-5 pb-5">
        <div className="flex flex-wrap items-center gap-x-4 gap-y-1">
          <LineTitle stretch textClassName="type-panel-title whitespace-nowrap">
            {COPY.special}
          </LineTitle>
          <Renews prefix={COPY.renewOne} when={renewsLabel(special.renewsAt, now)} />
        </div>
        <p className="text-text type-body-strong">{special.title}</p>
        {sign && (
          <p className="-mt-2 text-text-muted type-meta">
            Elemento della stagione:{' '}
            <b className="text-text-soft">{ELEMENT_LABELS[SIGN_ELEMENT[sign]]}</b>
          </p>
        )}
        <div className="grid grid-cols-[minmax(0,1fr)_auto] items-center gap-5">
          {special.completed ? (
            <Done />
          ) : (
            <ProgressLine title={special.title} progress={special.progress} />
          )}
          <span>
            <span className="sr-only">{COPY.rewardLabel(special.reward)}</span>
            <span aria-hidden="true">
              <CreditAmount
                amount={special.reward}
                size="s"
                label={false}
                sign="+"
                tone={special.completed ? 'muted' : 'gold'}
              />
            </span>
          </span>
        </div>
        {sign && (
          <p className="flex items-start gap-3 border-t border-line-soft pt-3">
            <span
              aria-hidden="true"
              className={`mt-px font-symbol text-[1.25rem] leading-none ${special.ascendantClaimed ? 'text-text-muted' : 'text-gold'}`}
            >
              {SIGN_GLYPHS[sign]}
            </span>
            {special.ascendantClaimed ? (
              <span className="text-text-muted type-meta">{COPY.ascendantClaimed}</span>
            ) : (
              <span className="flex flex-col">
                <span className="text-text type-meta-strong">
                  + {COPY.ascendant(SIGN_LABELS[sign])}
                </span>
                <span className="text-text-muted type-caption">{COPY.ascendantFirst}</span>
              </span>
            )}
          </p>
        )}
      </div>
    </TilePanel>
  )
}

/**
 * Missioni (tavola Missioni, X04): cosa fare oggi, in settimana e nel mese, quanto vale, quanto
 * manca. Dati del backend (`GET /api/missions`); i crediti arrivano da soli, non c'è niente da
 * riscuotere. A sinistra le missioni del giorno e della settimana (liste che scorrono: il backend
 * può aggiungerne) e il mazzo natale (una volta sola, largo: carte e stato affiancati), a destra la sfida speciale, l'evento del mese e come si contano: avanzano solo
 * le sfide premiate, e la pagina lo dice, altrimenti tre sfide con lo stesso amico che valgono 1
 * sembrerebbero un errore. "Nuova sfida" in testata: è l'unico modo per avanzare. La pagina è
 * ferma su desktop; si aggiorna da sola dopo ogni sfida, ogni Rotolo visto e ogni missione
 * completata.
 */
export function MissionsPage() {
  const { board, updatedAt } = useMissions()
  const { daily, weekly, special, monthly, rewardedChallenges } = board
  // "Adesso" è l'ora dei dati (niente orologio durante il disegno)
  const now = updatedAt
  // Telefono: una scheda alla volta (Oggi, Settimana, Speciali) invece di cinque pannelli impilati
  const isTablet = useMediaQuery(MEDIA.tablet)
  const [tab, setTab] = useState<'day' | 'week' | 'special'>('day')
  const show = (t: typeof tab) => isTablet || tab === t
  const doneOf = (items: { completed: boolean }[]) =>
    `${items.filter((m) => m.completed).length}/${items.length}`

  return (
    <main className="mx-auto flex w-full max-w-360 flex-col px-4 pt-(--shell-top) pb-(--shell-bottom) xl:h-dvh xl:px-8">
      <title>Missioni · Zodiax Arena</title>
      <PorticoBackdrop />
      <PageHeader
        title={COPY.title}
        aside={
          <GoldLink to={newChallengePath()} className="w-50 max-sm:w-full">
            {COPY.newChallenge}
          </GoldLink>
        }
      >
        {/* Come si contano: senza questa riga, tre sfide con lo stesso amico che valgono 1
            sembrerebbero un errore */}
        <p className="flex flex-wrap items-center gap-x-4 gap-y-1 text-text-muted type-meta">
          <span className="flex items-center gap-3">
            <span className="text-text type-meta-strong">{COPY.rewardedToday}</span>
            <Constellation progress={rewardedChallenges} width={84} />
            <span className="text-text-soft tabular-nums">
              {rewardedChallenges.done}/{rewardedChallenges.total}
            </span>
          </span>
          <span>{COPY.rulesText}</span>
        </p>
      </PageHeader>
      {!isTablet && (
        <div
          role="tablist"
          aria-label={COPY.tabs.label}
          className="mt-5 flex gap-4 max-[22.5rem]:gap-3"
        >
          {(
            [
              ['day', COPY.tabs.day, doneOf(daily.items)],
              ['week', COPY.tabs.week, doneOf(weekly.items)],
              ['special', COPY.tabs.special, null],
            ] as const
          ).map(([key, label, count]) => (
            <button
              key={key}
              type="button"
              role="tab"
              aria-selected={tab === key}
              onClick={() => setTab(key)}
              className={`relative inline-flex min-h-11 cursor-pointer items-center gap-1.5 border-0 bg-transparent p-0 type-button tracking-[0.08em] uppercase max-[22.5rem]:text-[0.8125rem] max-[22.5rem]:tracking-[0.04em] ${tab === key ? 'text-nav-ink-active' : 'text-tab-ink'}`}
            >
              {label}
              {count && (
                <span className="font-sans text-text-muted normal-case tabular-nums type-caption">
                  {count}
                </span>
              )}
              {tab === key && (
                <span
                  aria-hidden="true"
                  className="absolute inset-x-0 bottom-0 h-0.5 bg-(image:--za-tab-underline)"
                />
              )}
            </button>
          ))}
        </div>
      )}
      <div className="mt-6 grid min-h-0 flex-1 grid-cols-[minmax(0,1fr)] gap-8 pb-4 max-md:mt-4 xl:grid-cols-[minmax(0,1fr)_25rem] xl:pb-8">
        <div className="flex min-h-0 flex-col gap-6 xl:h-full">
          {show('day') && (
            <ScrollPanel
              title={COPY.daily}
              aside={<Renews prefix={COPY.renew} when={renewsLabel(daily.renewsAt, now)} />}
            >
              {daily.items.length === 0 ? (
                <li className="py-3 text-text-muted type-body">{COPY.empty}</li>
              ) : (
                daily.items.map((m) => <MissionRow key={m.id} mission={m} />)
              )}
            </ScrollPanel>
          )}
          {show('week') && (
            <ScrollPanel
              title={COPY.weekly}
              aside={<Renews prefix={COPY.renew} when={renewsLabel(weekly.renewsAt, now)} />}
            >
              {weekly.items.length === 0 ? (
                <li className="py-3 text-text-muted type-body">{COPY.empty}</li>
              ) : (
                weekly.items.map((m) => <MissionRow key={m.id} mission={m} />)
              )}
            </ScrollPanel>
          )}
          {show('special') && <NatalDeckPanel />}
        </div>

        <div className={`flex min-h-0 flex-col gap-6 xl:h-full ${show('special') ? '' : 'hidden'}`}>
          {special && <SpecialPanel special={special} now={now} />}
          {monthly && monthly.items.length > 0 && (
            <ScrollPanel
              className="min-h-38"
              title={COPY.monthly}
              aside={<Renews prefix={COPY.until} when={lastDayLabel(monthly.renewsAt)} />}
            >
              {monthly.items.map((m) => (
                <MissionRow key={m.id} mission={m} stacked />
              ))}
            </ScrollPanel>
          )}
        </div>
      </div>
    </main>
  )
}
