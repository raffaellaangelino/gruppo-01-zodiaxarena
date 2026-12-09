import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router'
import { MockDataNotice } from '@/app/shell/MockDataNotice'
import { PATHS, matchVerdictPath } from '@/app/paths'
import { ArenaBackdrop } from '@/components/arena/ArenaBackdrop'
import { ArenaTopBar } from '@/components/arena/ArenaTopBar'
import { SecondaryLink } from '@/components/ui/SecondaryButton'
import { Icon } from '@/components/ui/Icon'
import { MEDIA } from '@/config/breakpoints'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { MatchNotFound } from '@/features/matches/components/MatchNotFound'
import {
  ArenaCreatureCard,
  type CardMotion,
  type OpenStat,
} from '@/features/matches/components/arena/ArenaCreatureCard'
import { ReplayChronicle, Sentence } from '@/features/matches/components/arena/ReplayChronicle'
import { ReplayControls } from '@/features/matches/components/arena/ReplayControls'
import { ReplayPlate } from '@/features/matches/components/arena/ReplayPlate'
import { RoundSeal } from '@/features/matches/components/arena/RoundSeal'
import { RoundTrack } from '@/features/matches/components/arena/RoundTrack'
import { StatBreakdown } from '@/features/matches/components/arena/StatBreakdown'
import { VerdictCta } from '@/features/matches/components/arena/VerdictCta'
import { useReplay } from '@/features/matches/hooks/useReplay'
import { ReplayMotionContext } from '@/features/matches/hooks/useReplayMotion'
import { MATCH_COPY } from '@/features/matches/messages'
import { useCatalog } from '@/features/cards/queries'
import { matchCardImage } from '@/features/matches/hooks/useMatchCardImage'
import { MOTION } from '@/features/matches/motion'
import { MATCH_IS_SAMPLE, useMarkMatchSeen, useMatch } from '@/features/matches/queries'
import { buildReplay, firstStepOfRound } from '@/features/matches/replay'
import type { Match, MatchSide } from '@/features/matches/types'

const COPY = MATCH_COPY.arena

/**
 * Larghezza della carta in arena. Su desktop segue l'altezza dello schermo, così la carta resta
 * sotto la piastra e sopra la pozza di luce anche sugli schermi bassi (216 px a 900 di altezza).
 */
const CARD_WIDTH = 'w-[7.5rem] sm:w-[9.5rem] xl:w-[min(13.5rem,24dvh)]'

/**
 * Posizioni sulla key art dell'arena (come il Verdetto): le pozze di luce a 29,7% e 70,1%, a
 * 54,2% di altezza. La carta poggia sulla pozza: sale della sua altezza (larghezza × 1,4).
 */
const POOL_X: Record<'me' | 'opponent', string> = {
  me: 'xl:left-[29.7%]',
  opponent: 'xl:left-[70.1%]',
}
const CARD_TOP = 'xl:top-[calc(54.2%-min(18.9rem,33.6dvh)+0.375rem)]'

/**
 * Telefono: le due carte si fronteggiano in verticale e dividono l'altezza che resta tolte barra,
 * piastre, sigillo e comandi (circa 28rem): così la partita sta sempre in uno schermo.
 */
const CARD_WIDTH_MOBILE = 'w-[min(36vw,calc((100dvh-28rem)/2.8))]'

/**
 * Il Rotolo di Lachesi (S10, tavole Sfide-Rotolo e Sfide-Rotolo-Cronaca): la partita raccontata
 * nell'arena, un momento per volta. Se la partita non esiste o è di altri, l'avviso gentile.
 */
export function MatchReplayPage() {
  const { matchId } = useParams()
  const match = useMatch(Number(matchId))
  return match ? <MatchReplay match={match} /> : <MatchNotFound />
}

/** Il Racconto di una partita trovata: aprirlo la segna come vista. */
function MatchReplay({ match }: { match: Match }) {
  useMarkMatchSeen(match.id)
  const steps = useMemo(() => buildReplay(match), [match])
  // Le carte del primo round si scaricano appena arrivano i dati: quando l'animazione le distribuisce
  // sono già pronte (prima l'immagine si chiedeva solo in quel momento e la carta compariva in
  // ritardo, soprattutto su rete lenta)
  const { cards: catalogCards } = useCatalog()
  useEffect(() => {
    const first = steps.find((s) => s.creatures.A && s.creatures.B)
    if (!first) return
    for (const side of ['A', 'B'] as const) {
      const creature = first.creatures[side]
      const url = creature && matchCardImage(creature.card, catalogCards)
      if (url) new Image().src = url
    }
  }, [steps, catalogCards])
  const controls = useReplay(steps)
  const { step, atEnd, index, seek, pause, animate, speed } = controls
  const [chronicleOpen, setChronicleOpen] = useState(false)
  const [breakdown, setBreakdown] = useState<{ side: MatchSide; stat: OpenStat } | null>(null)

  const me = match.me
  const opponent: MatchSide = me === 'A' ? 'B' : 'A'
  const hpTotal = Math.max(steps[0].hp.A, steps[0].hp.B)
  const verdict = matchVerdictPath(match.id)
  const openCreature = breakdown ? step.creatures[breakdown.side] : null
  const motionState = useMemo(() => ({ animate, speed, runKey: index }), [animate, speed, index])
  const { change } = step
  const isDesktop = useMediaQuery(MEDIA.desktop)

  // Telefono: una vibrazione breve all'impatto (più lunga se una carta cade), dove il browser la
  // permette (Android) e se il giocatore non ha chiesto di ridurre il movimento
  useEffect(() => {
    if (isDesktop || !animate || step.kind !== 'clash') return
    if (typeof navigator === 'undefined' || typeof navigator.vibrate !== 'function') return
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
    const fell = change.fell.A || change.fell.B
    const timer = window.setTimeout(
      () => navigator.vibrate(fell ? [20, 60, 40] : 18),
      MOTION.clash.impact / speed,
    )
    return () => window.clearTimeout(timer)
  }, [index, isDesktop, animate, speed, step.kind, change.fell.A, change.fell.B])

  /** Cosa fa la creatura di un lato in questo momento (i movimenti della carta). */
  const cardMotion = (side: MatchSide): CardMotion => {
    const hit = change.hits[side]
    return {
      entering: step.kind === 'enter' && change.actor === side,
      lunge: step.kind === 'clash',
      hit: hit ? { before: hit.before, amount: hit.amount } : null,
      boost:
        step.kind === 'advantage' && change.actor === side && step.advantage
          ? step.advantage.amount
          : null,
      falling: change.fell[side],
      hpLoss: change.fell[side] && step.hpLost[side] > 0 ? step.hpLost[side] : null,
    }
  }

  // Esc chiude il calcolo aperto.
  useEffect(() => {
    if (!breakdown) return
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setBreakdown(null)
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [breakdown])

  /** Aprire un calcolo mette in pausa: chi legge i numeri non deve vederli cambiare. */
  const toggleStat = (side: MatchSide, stat: OpenStat) => {
    pause()
    setBreakdown((open) => (open?.side === side && open.stat === stat ? null : { side, stat }))
  }

  const seekRound = (round: number) => {
    const target = firstStepOfRound(steps, round)
    if (target >= 0) seek(target)
  }

  const plate = (side: MatchSide) => (
    <ReplayPlate
      player={match.players[side]}
      isMe={side === me}
      hp={step.hp[side]}
      hpLost={step.hpLost[side]}
      hpTotal={hpTotal}
      tokens={step.tokens[side]}
      fellNow={change.fell[side]}
      mirror={side !== me}
    />
  )

  const creature = (side: MatchSide) => {
    const current = step.creatures[side]
    if (!current) return <div aria-hidden="true" className={`aspect-[5/7] ${CARD_WIDTH}`} />
    return (
      <ArenaCreatureCard
        creature={current}
        justFell={step.kind === 'clash' && current.fallen}
        openStat={breakdown?.side === side ? breakdown.stat : null}
        onToggleStat={(stat) => toggleStat(side, stat)}
        side={side === me ? 'left' : 'right'}
        motion={cardMotion(side)}
        className={CARD_WIDTH}
      />
    )
  }

  if (!isDesktop) {
    const sideCard = (side: MatchSide) => {
      const current = step.creatures[side]
      if (!current)
        return <div aria-hidden="true" className={`aspect-[5/7] ${CARD_WIDTH_MOBILE}`} />
      const mine = side === me
      return (
        <ArenaCreatureCard
          creature={current}
          justFell={step.kind === 'clash' && current.fallen}
          openStat={breakdown?.side === side ? breakdown.stat : null}
          onToggleStat={(stat) => toggleStat(side, stat)}
          side={mine ? 'left' : 'right'}
          motion={cardMotion(side)}
          className={CARD_WIDTH_MOBILE}
          // L'avversario in alto a destra con nome e bonus a sinistra; tu in basso a sinistra
          infoSide={mine ? 'end' : 'start'}
          lungeAxis={mine ? 'up' : 'down'}
          plateDirection={mine ? 'down' : 'up'}
        />
      )
    }
    const compactPlate = (side: MatchSide) => (
      <ReplayPlate
        player={match.players[side]}
        isMe={side === me}
        hp={step.hp[side]}
        hpLost={step.hpLost[side]}
        hpTotal={hpTotal}
        tokens={step.tokens[side]}
        fellNow={change.fell[side]}
        compact
      />
    )
    const exitLink = (
      <Link
        to={PATHS.challenges}
        aria-label={COPY.exit}
        className="flex h-11 items-center gap-1.5 text-gold-bright no-underline text-shadow-scene type-meta-strong"
      >
        <Icon name="indietro" size={16} />
        {COPY.exitShort}
      </Link>
    )
    const skipLink = (
      <Link
        to={verdict}
        aria-label={MATCH_COPY.skip}
        className="flex h-11 items-center rounded-pill bg-[rgba(10,15,34,0.82)] px-4 font-display text-[0.75rem] font-bold tracking-[0.12em] text-gold-bright uppercase no-underline shadow-[inset_0_0_0_1px_rgba(217,185,124,0.55)]"
      >
        {COPY.skipShort}
      </Link>
    )
    const seal = (
      <RoundSeal
        round={step.round}
        advantage={step.advantage}
        roundChanged={index > 0 && steps[index - 1].round !== step.round}
        advantageNow={step.kind === 'advantage'}
        compact
      />
    )
    // La riga della Cronaca: la frase del passo; un tocco mette in pausa e apre la Cronaca intera.
    // Alla fine al suo posto c'è «Vai al verdetto».
    const ticker = atEnd ? (
      <VerdictCta to={verdict} className="inline-flex" />
    ) : (
      <button
        type="button"
        aria-label={COPY.openChronicle}
        onClick={() => {
          pause()
          setChronicleOpen(true)
        }}
        className="flex w-full cursor-pointer items-center gap-3 rounded-control border-0 bg-[rgba(10,15,34,0.82)] px-4 py-2.5 text-left text-text shadow-[inset_0_0_0_1px_rgba(217,185,124,0.35)] type-meta"
      >
        <Icon name="rotolo" size={18} className="shrink-0 text-gold-bright" />
        <span className="line-clamp-2 min-w-0 flex-1">
          <Sentence segments={step.text} />
        </span>
        <Icon name="espandi" size={16} className="shrink-0 rotate-180 text-gold-bright" />
      </button>
    )
    const track = (
      <RoundTrack
        turn={step.turn}
        round={step.round}
        total={match.rounds}
        onSeekRound={seekRound}
        cut={atEnd}
      />
    )
    const overlays = (
      <>
        {breakdown && openCreature && (
          <StatBreakdown
            creature={openCreature}
            stat={breakdown.stat}
            onClose={() => setBreakdown(null)}
            className="fixed inset-x-4 bottom-44 z-20"
          />
        )}

        {/* La Cronaca intera sale dal basso, sopra la partita */}
        {chronicleOpen && (
          <div className="fixed inset-0 z-30 flex flex-col items-center justify-end">
            <button
              type="button"
              aria-label={COPY.closeChronicle}
              onClick={() => setChronicleOpen(false)}
              className="absolute inset-0 cursor-default border-0 bg-[rgba(5,7,15,0.85)]"
            />
            <ReplayChronicle
              steps={steps}
              index={index}
              open
              onToggle={() => setChronicleOpen(false)}
              onSeek={seek}
              className="relative h-[62dvh] w-[calc(100%-1rem)] max-w-[36rem] motion-safe:animate-enter"
            />
          </div>
        )}

        {MATCH_IS_SAMPLE && <MockDataNotice />}
      </>
    )
    const heading = (
      <>
        <title>{`${MATCH_COPY.chronicleTitle} · Zodiax Arena`}</title>
        <ArenaBackdrop />
        <h1 className="sr-only">
          {COPY.title(match.players[me].nickname, match.players[opponent].nickname)}
        </h1>
      </>
    )

    return (
      <ReplayMotionContext value={motionState}>
        {/* Telefono e tablet: la partita a schermo intero, ferma; si gioca con il pollice in basso */}
        <main className="relative flex h-dvh flex-col overflow-hidden">
          {heading}
          <div className="relative z-10 flex shrink-0 items-center justify-between px-4 pt-[max(0.75rem,env(safe-area-inset-top))]">
            {exitLink}
            {skipLink}
          </div>

          <div className="relative z-10 mt-2 shrink-0 px-3">{compactPlate(opponent)}</div>

          {/* Margini larghi: le carte cadute si inclinano e non devono uscire dallo schermo */}
          <div className="relative flex min-h-0 flex-1 flex-col justify-evenly px-7">
            <div className="flex justify-end">{sideCard(opponent)}</div>
            {seal}
            <div className="flex justify-start">{sideCard(me)}</div>
          </div>

          <div className="relative z-10 shrink-0 px-3">{compactPlate(me)}</div>

          <div className="relative z-10 flex shrink-0 flex-col items-center gap-3 px-3 pt-3 pb-[max(1rem,env(safe-area-inset-bottom))]">
            {ticker}
            <div className="pt-4">{track}</div>
            <div className="-translate-x-8">
              <ReplayControls controls={controls} />
            </div>
          </div>
          {overlays}
        </main>
      </ReplayMotionContext>
    )
  }

  return (
    <ReplayMotionContext value={motionState}>
      <main className="relative min-h-dvh overflow-hidden xl:h-dvh">
        <title>{`${MATCH_COPY.chronicleTitle} · Zodiax Arena`}</title>
        <ArenaBackdrop />
        <h1 className="sr-only">
          {COPY.title(match.players[me].nickname, match.players[opponent].nickname)}
        </h1>
        <ArenaTopBar
          backTo={PATHS.challenges}
          backLabel={COPY.exit}
          action={<SecondaryLink to={verdict}>{MATCH_COPY.skip}</SecondaryLink>}
        />

        {/* Mobile e tablet: in colonna, l'avversario in alto e chi guarda in basso.
          Desktop (xl): la composizione della tavola, sulle pozze di luce. */}
        <div className="flex flex-col items-center gap-5 px-4 pt-20 pb-8 xl:contents">
          <div
            className={`order-1 xl:absolute xl:top-[9.3%] xl:-translate-x-1/2 ${POOL_X.opponent}`}
          >
            {plate(opponent)}
          </div>

          <div className="order-2 flex items-start justify-center gap-2 sm:gap-6 xl:contents">
            <div className={`xl:absolute xl:-translate-x-1/2 ${CARD_TOP} ${POOL_X.me}`}>
              {creature(me)}
            </div>
            {/* A fine partita il blocco si appoggia dal basso e cresce verso l'alto: il pulsante
              resta tra le due carte, sopra i nomi e i bonus (che sono più larghi delle carte). */}
            <div
              className={`self-center pt-4 xl:absolute xl:left-1/2 xl:-translate-x-1/2 xl:pt-0 ${
                atEnd ? 'xl:bottom-[calc(45.8%+1.625rem)]' : 'xl:top-[calc(54.2%-7.375rem)]'
              }`}
            >
              <RoundSeal
                round={step.round}
                advantage={step.advantage}
                roundChanged={index > 0 && steps[index - 1].round !== step.round}
                advantageNow={step.kind === 'advantage'}
              >
                {atEnd && <VerdictCta to={verdict} className="mt-3 hidden xl:inline-flex" />}
              </RoundSeal>
            </div>
            <div className={`xl:absolute xl:-translate-x-1/2 ${CARD_TOP} ${POOL_X.opponent}`}>
              {creature(opponent)}
            </div>
          </div>

          {/* Mobile e tablet: tra le carte non c'è spazio, il pulsante ha una riga sua */}
          {atEnd && <VerdictCta to={verdict} className="order-2 mt-2 inline-flex xl:hidden" />}

          <div className={`order-3 xl:absolute xl:top-[9.3%] xl:-translate-x-1/2 ${POOL_X.me}`}>
            {plate(me)}
          </div>

          {breakdown && openCreature && (
            <StatBreakdown
              creature={openCreature}
              stat={breakdown.stat}
              onClose={() => setBreakdown(null)}
              className={`fixed inset-x-4 bottom-24 z-20 sm:inset-x-auto sm:left-1/2 sm:w-72 sm:-translate-x-1/2 xl:absolute xl:top-[33%] xl:bottom-auto xl:w-62 ${
                breakdown.side === me
                  ? 'xl:left-[calc(29.7%-min(6.75rem,12dvh)-1rem)] xl:-translate-x-full'
                  : 'xl:left-[calc(70.1%+min(6.75rem,12dvh)+1rem)] xl:translate-x-0'
              }`}
            />
          )}

          <ReplayChronicle
            steps={steps}
            index={index}
            open={chronicleOpen}
            onToggle={() => setChronicleOpen((o) => !o)}
            onSeek={seek}
            className={`order-4 w-full max-w-[27.5rem] xl:absolute xl:bottom-6 xl:left-6 xl:z-10 ${
              chronicleOpen ? 'h-64 xl:h-71' : 'h-36 xl:h-49'
            }`}
          />

          <div className="order-5 mt-6 xl:absolute xl:top-[84.7%] xl:left-1/2 xl:mt-0 xl:-translate-x-1/2">
            <RoundTrack
              turn={step.turn}
              round={step.round}
              total={match.rounds}
              onSeekRound={seekRound}
              cut={atEnd}
            />
          </div>

          <div className="order-6 -translate-x-8 xl:absolute xl:bottom-8 xl:left-1/2 xl:-translate-x-1/2">
            <ReplayControls controls={controls} />
          </div>
        </div>

        {MATCH_IS_SAMPLE && <MockDataNotice />}
      </main>
    </ReplayMotionContext>
  )
}
