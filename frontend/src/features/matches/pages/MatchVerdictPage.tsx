import { useEffect, useRef, useState, type CSSProperties } from 'react'
import { useParams } from 'react-router'
import { MockDataNotice } from '@/app/shell/MockDataNotice'
import { PATHS, matchPath, newChallengePath } from '@/app/paths'
import { ArenaBackdrop } from '@/components/arena/ArenaBackdrop'
import { ArenaPlayer } from '@/components/arena/ArenaPlayer'
import { ArenaTopBar } from '@/components/arena/ArenaTopBar'
import { Dialog } from '@/components/overlay/Dialog'
import { GoldLink } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { MEDIA } from '@/config/breakpoints'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { SecondaryLink } from '@/components/ui/SecondaryButton'
import { endSummary, keyMoments } from '@/features/matches/chronicle'
import { MatchCardImage } from '@/features/matches/components/MatchCardImage'
import { VerdictReward } from '@/features/matches/components/arena/VerdictReward'
import { MATCH_COPY } from '@/features/matches/messages'
import { MatchNotFound } from '@/features/matches/components/MatchNotFound'
import { useAnimatedValue } from '@/features/matches/hooks/useAnimatedValue'
import { prefersReducedMotion } from '@/features/matches/hooks/useReplayMotion'
import { MATCH_IS_SAMPLE, useMatch } from '@/features/matches/queries'
import type { Match, MatchSide } from '@/features/matches/types'
import './verdict.css'

/** PV iniziali se il log non ha round (regolamento: 10). */
const STARTING_HP = 10

/**
 * Da quando parte un pezzo della sequenza d'ingresso (tempi in verdict.css).
 *
 * @param phase Fase della sequenza.
 * @param after Ritardo in più, in ms (es. un momento dopo l'altro).
 * @returns Lo stile con la variabile `--d`.
 */
const at = (
  phase: 'summary' | 'word' | 'phrase' | 'players' | 'outcome' | 'moments' | 'actions',
  after = 0,
): CSSProperties =>
  ({
    '--d': after ? `calc(var(--verdict-${phase}) + ${after}ms)` : `var(--verdict-${phase})`,
  }) as CSSProperties

/** Colore della parola dell'esito (gen_ar.verdetto). */
const OUTCOME_COLORS = {
  WIN: 'text-nav-ink-active',
  LOSS: 'text-(--za-verdict-loss)',
  DRAW: 'text-text',
} as const

/**
 * Verdetto (S10, tavole Sfide-Verdetto, Sfide-Sconfitta, Sfide-Pareggio): la stessa arena del
 * Rotolo. In alto perché è finita, l'esito e la frase di Atropo; sulle pozze di luce i due
 * giocatori con i PV finali (chi perde è spento); davanti al trono la ricompensa; sotto i
 * momenti che hanno deciso la partita e le azioni: Rivincita e Modifica il Cielo (l'eroica
 * cambia con l'esito).
 *
 * Rispetto alla tavola mancano, finché il backend non li ha: la cascata dello spareggio e il
 * riepilogo per creatura.
 */
export function MatchVerdictPage() {
  const { matchId } = useParams()
  const match = useMatch(Number(matchId))
  return match ? <MatchVerdict match={match} /> : <MatchNotFound />
}

/** Il Verdetto di una partita trovata. */
function MatchVerdict({ match }: { match: Match }) {
  const opponent: MatchSide = match.me === 'A' ? 'B' : 'A'
  const { word, phrase } = MATCH_COPY.outcome[match.outcome]
  const moments = keyMoments(match)
  const won = match.outcome === 'WIN'
  const rematchTo = newChallengePath(match.players[opponent].id)
  const loser: MatchSide | null =
    match.outcome === 'DRAW' ? null : match.outcome === 'WIN' ? opponent : match.me
  const role = (side: MatchSide) =>
    loser === null ? '' : side === loser ? 'verdict-loser' : 'verdict-winner'

  // I PV scendono dal valore d'inizio partita a quello finale, quando l'esito è chiaro.
  const firstRound = match.events.find((e) => e.type === 'ROUND')
  const startHp = firstRound?.type === 'ROUND' ? firstRound.hp : { A: STARTING_HP, B: STARTING_HP }
  const hpOf = (side: MatchSide) => ({
    to: match.finalHp[side],
    from: startHp[side],
    mode: 'count' as const,
    delay: 1500,
    duration: 700,
    speed: 1,
    active: true,
    runKey: match.id,
  })
  const myHp = useAnimatedValue(hpOf(match.me))
  const opponentHp = useAnimatedValue(hpOf(opponent))
  // Telefono (rev. 07/12, richiesta dell'utente): il verdetto sta in uno schermo; i momenti
  // decisivi si aprono in un foglio dal basso invece di allungare la pagina
  const isPhone = !useMediaQuery(MEDIA.tablet)
  const vibratedMatch = useRef<number | null>(null)
  useEffect(() => {
    if (!isPhone || !won || vibratedMatch.current === match.id) return
    if (prefersReducedMotion() || typeof navigator.vibrate !== 'function') return
    vibratedMatch.current = match.id
    navigator.vibrate([60, 50, 100])
  }, [isPhone, won, match.id])

  const [momentsOpen, setMomentsOpen] = useState(false)
  const momentsSheetList = (
    <ol className="flex flex-col divide-y divide-line-soft">
      {moments.map((moment) => (
        <li key={`${moment.rounds}-${moment.lead}`} className="flex items-center gap-3 py-3">
          <MatchCardImage card={moment.card} />
          <span className="flex min-w-0 flex-col gap-1">
            <span className="type-eyebrow tracking-[0.12em] text-gold uppercase">
              Round {moment.rounds}
            </span>
            <span className="text-text type-meta">
              {moment.lead} <b>{moment.card.name}</b>
              {moment.tail}
            </span>
          </span>
        </li>
      ))}
    </ol>
  )
  const momentsList = (
    <ol className="relative flex flex-col gap-6 md:flex-row md:justify-between">
      <span
        aria-hidden="true"
        style={at('moments', 150)}
        className="verdict-thread absolute top-1.5 right-[9rem] left-[9rem] hidden h-px bg-(image:--za-verdict-thread) md:block"
      />
      {moments.map((moment, i) => (
        <li
          key={`${moment.rounds}-${moment.lead}`}
          style={at('moments', 250 + i * 180)}
          className="verdict-fade relative flex flex-col items-center gap-2 text-center md:w-72"
        >
          <span
            aria-hidden="true"
            style={at('moments', 250 + i * 180)}
            className="verdict-pop size-3 rotate-45 bg-nav-ink-active shadow-[0_0_0_3px_#0B0E35,0_0_0_4px_rgba(232,176,75,0.7)]"
          />
          <span className="type-eyebrow tracking-[0.12em] text-gold uppercase">
            Round {moment.rounds}
          </span>
          <span className="flex items-center gap-3 text-left">
            <MatchCardImage card={moment.card} />
            <span className="text-text text-shadow-scene type-meta">
              {moment.lead} <b>{moment.card.name}</b>
              {moment.tail}
            </span>
          </span>
        </li>
      ))}
    </ol>
  )

  return (
    <main className="verdict relative flex min-h-dvh flex-col items-center gap-8 overflow-hidden px-4 pt-24 pb-28 max-md:gap-6 md:block md:p-0">
      <title>{`${word} · Zodiax Arena`}</title>
      <ArenaBackdrop glow={won} />
      <ArenaTopBar
        backTo={PATHS.challenges}
        backLabel={MATCH_COPY.back}
        action={
          <SecondaryLink to={matchPath(match.id)} aria-label={MATCH_COPY.replay}>
            <span className="sm:hidden">{MATCH_COPY.replayShort}</span>
            <span className="max-sm:hidden">{MATCH_COPY.replay}</span>
          </SecondaryLink>
        }
      />

      <header className="flex flex-col items-center gap-3 text-center text-shadow-scene md:absolute md:inset-x-0 md:top-[11.5%]">
        <p
          className="verdict-fade type-eyebrow tracking-[0.12em] text-gold uppercase"
          style={at('summary')}
        >
          {endSummary(match)}
        </p>
        <h1
          style={at('word')}
          className={`verdict-word font-display text-[2.75rem] leading-none font-black tracking-[0.06em] uppercase md:text-[3.5rem] ${OUTCOME_COLORS[match.outcome]}`}
        >
          {word}
        </h1>
        <p className="verdict-fade text-text-soft italic type-body" style={at('phrase')}>
          {phrase} <span className="text-text-muted not-italic">· {MATCH_COPY.atropo}</span>
        </p>
      </header>

      <div className="flex gap-6 max-md:w-full max-md:justify-center max-md:gap-4 md:contents">
        <ArenaPlayer
          nickname={match.players[match.me].nickname}
          isMe
          faction={match.players[match.me].faction}
          hp={myHp}
          dimmed={match.outcome === 'LOSS'}
          style={at('players')}
          className={`verdict-rise ${role(match.me)} max-md:w-auto max-md:max-w-40 max-md:min-w-0 max-md:flex-1 md:absolute md:top-[calc(54.2%-0.75rem)] md:left-[29.7%] md:-translate-x-1/2 md:-translate-y-[calc(100%-3.5rem)]`}
        />
        <ArenaPlayer
          nickname={match.players[opponent].nickname}
          faction={match.players[opponent].faction}
          hp={opponentHp}
          dimmed={won}
          style={at('players', 120)}
          className={`verdict-rise ${role(opponent)} max-md:w-auto max-md:max-w-40 max-md:min-w-0 max-md:flex-1 md:absolute md:top-[calc(54.2%-0.75rem)] md:left-[70.1%] md:-translate-x-1/2 md:-translate-y-[calc(100%-3.5rem)]`}
        />
      </div>

      {match.rewards && (
        <VerdictReward
          rewards={match.rewards}
          outcome={match.outcome}
          playedAt={match.playedAt}
          opponent={match.players[opponent].nickname}
          style={at('outcome')}
          className="verdict-rise md:absolute md:top-[43.3%] md:left-1/2 md:w-[22rem] md:-translate-x-1/2 md:[@media(max-height:820px)]:top-[39%]"
        />
      )}

      <section className="flex w-full flex-col items-center gap-10 md:absolute md:inset-x-0 md:top-[66%] md:bottom-8 md:justify-center">
        {moments.length > 0 && isPhone && (
          <button
            type="button"
            onClick={() => setMomentsOpen(true)}
            style={at('moments')}
            className="verdict-fade flex w-full max-w-sm cursor-pointer items-center justify-between gap-3 rounded-control border-0 bg-surface-2/70 px-4 py-3 text-left inset-ring inset-ring-gold/40"
          >
            <span className="flex flex-col">
              <span className="type-eyebrow tracking-[0.12em] text-gold uppercase">
                {MATCH_COPY.moments[match.outcome]}
              </span>
              <span className="text-text-soft type-meta">
                {MATCH_COPY.momentsCount(moments.length)}
              </span>
            </span>
            <Icon name="avanti" size={18} className="shrink-0 text-gold-bright" />
          </button>
        )}
        {moments.length > 0 && !isPhone && (
          <div className="flex w-full max-w-[57.75rem] flex-col gap-4">
            <h2
              className="verdict-fade type-eyebrow tracking-[0.12em] text-gold uppercase text-shadow-scene"
              style={at('moments')}
            >
              {MATCH_COPY.moments[match.outcome]}
            </h2>
            {momentsList}
          </div>
        )}
        <div
          // Telefono: le due azioni ferme in fondo, sotto il pollice; sopra scorre il riepilogo
          className="verdict-rise flex flex-col-reverse items-center gap-3 max-md:fixed max-md:inset-x-0 max-md:bottom-0 max-md:z-20 max-md:flex-row max-md:bg-[linear-gradient(to_top,var(--za-bg-deep)_65%,transparent)] max-md:px-4 max-md:pt-6 max-md:pb-[max(1rem,env(safe-area-inset-bottom))] sm:flex-row md:gap-4 max-md:[&>*]:w-auto max-md:[&>*]:min-w-0 max-md:[&>*]:flex-1 max-md:[&>*]:px-3"
          style={at('actions')}
        >
          {won ? (
            <>
              <SecondaryLink to={PATHS.deck} className="w-58 max-md:flex-[1.5]!">
                {MATCH_COPY.editSky}
              </SecondaryLink>
              <GoldLink hero size={isPhone ? 'm' : 'l'} to={rematchTo} className="w-58">
                {MATCH_COPY.rematch}
              </GoldLink>
            </>
          ) : (
            <>
              <SecondaryLink to={rematchTo} className="w-58">
                {MATCH_COPY.rematch}
              </SecondaryLink>
              <GoldLink to={PATHS.deck} className="w-58 max-md:flex-[1.5]!">
                {MATCH_COPY.editSky}
              </GoldLink>
            </>
          )}
        </div>
      </section>
      {isPhone && momentsOpen && (
        <Dialog
          sheet
          label={MATCH_COPY.moments[match.outcome]}
          onClose={() => setMomentsOpen(false)}
          className="max-w-[36rem]"
        >
          <div className="flex flex-col gap-2 px-5 pt-6 pb-3">
            <h2 className="pr-14 type-eyebrow tracking-[0.12em] text-gold uppercase">
              {MATCH_COPY.moments[match.outcome]}
            </h2>
            {momentsSheetList}
          </div>
        </Dialog>
      )}
      {MATCH_IS_SAMPLE && <MockDataNotice />}
    </main>
  )
}
