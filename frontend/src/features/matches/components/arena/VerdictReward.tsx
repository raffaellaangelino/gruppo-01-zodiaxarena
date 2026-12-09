import type { CSSProperties } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Coin } from '@/components/ui/Coin'
import { useCatalog } from '@/features/cards/queries'
import { MATCH_COPY } from '@/features/matches/messages'
import type { MatchOutcome, MatchRewards } from '@/features/matches/types'
import { missionsQuery } from '@/features/missions/queries'
import { parseApiDate } from '@/lib/dates'

const COPY = MATCH_COPY.reward

/** Vero se la partita è stata giocata oggi (ora locale): solo allora "oggi" ha senso. */
function playedToday(playedAt: string | null): boolean {
  if (!playedAt) return false
  return new Date(parseApiDate(playedAt)).toDateString() === new Date().toDateString()
}

/** Proprietà di {@link VerdictReward}. */
export interface VerdictRewardProps {
  rewards: MatchRewards
  outcome: MatchOutcome
  playedAt: string | null
  opponent: string
  className?: string
  style?: CSSProperties
}

/**
 * La ricompensa davanti al trono (FOUNDATIONS, Verdetto): la Moneta, i crediti con la parola
 * "crediti" e da dove vengono ("Sfida vinta · 3 di 5 premiate oggi"). Sotto, una riga per le
 * missioni completate e una per l'Ascendente della stagione, mai un secondo riquadro.
 *
 * Senza crediti la Moneta è spenta. Il backend non dice perché: se la partita è di oggi e le
 * sfide premiate oggi sono meno del limite, l'unico motivo è il limite contro lo stesso
 * avversario; altrimenti si dice la regola, senza indovinare.
 */
export function VerdictReward({
  rewards,
  outcome,
  playedAt,
  opponent,
  className = '',
  style,
}: VerdictRewardProps) {
  const catalog = useCatalog()
  const today = playedToday(playedAt)
  // Il conteggio di oggi viene dalle Missioni; se non rispondono, la riga ne fa a meno
  const daily = useQuery({ ...missionsQuery, enabled: today }).data?.rewardedChallenges
  const rewarded = rewards.credits > 0
  const ascendant =
    rewards.ascendantId === null ? null : (catalog.byId.get(rewards.ascendantId)?.name ?? null)
  const missionCredits = rewards.missions.reduce((sum, m) => sum + m.reward, 0)

  const source = outcome === 'WIN' ? COPY.won : COPY.played
  const detail = rewarded
    ? daily && today
      ? `${source} · ${COPY.today(daily.done, daily.total)}`
      : source
    : today && daily && daily.done < daily.total
      ? COPY.alreadyAgainst(opponent)
      : COPY.rule

  return (
    <div
      // Negli schermi bassi (fino a 820 px) il blocco si stringe per non toccare il filo dei momenti
      className={`flex flex-col items-center gap-2 text-center text-shadow-scene md:[@media(max-height:820px)]:gap-1.5 md:[@media(max-height:820px)]:[&>svg]:size-14 ${className}`}
      style={style}
    >
      <Coin size={72} off={!rewarded} />
      {rewarded ? (
        <p className="mt-1 font-display text-[2rem] leading-none font-bold text-nav-ink-active md:[@media(max-height:820px)]:text-[1.75rem]">
          {COPY.credits(rewards.credits)}{' '}
          <span className="text-[1.0625rem] tracking-[0.06em] uppercase">{COPY.creditsWord}</span>
        </p>
      ) : (
        <p className="mt-1 text-text type-body-strong">
          {today && daily && daily.done >= daily.total ? COPY.exhausted : COPY.none}
        </p>
      )}
      <p className="text-text-muted type-meta">{detail}</p>
      {rewards.missions.length > 0 && (
        <p className="text-gold-bright type-meta-strong">
          {rewards.missions.length === 1
            ? COPY.mission(rewards.missions[0].title, rewards.missions[0].reward)
            : COPY.missions(rewards.missions.length, missionCredits)}
        </p>
      )}
      {ascendant && (
        <p className="text-gold-bright type-meta-strong">{COPY.ascendant(ascendant)}</p>
      )}
    </div>
  )
}
