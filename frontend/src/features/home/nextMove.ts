import type { WaitingItem } from '@/features/home/types'

type ChallengeItem = Extract<WaitingItem, { kind: 'CHALLENGE_RECEIVED' }>
type TradeItem = Extract<WaitingItem, { kind: 'TRADE_RECEIVED' }>

/** La prossima mossa della Home: una sola cosa in evidenza, il resto contato. */
export interface NextMove {
  /** La cosa da fare per prima: una sfida ricevuta o, se non ce ne sono, uno scambio. */
  focus: ChallengeItem | TradeItem
  /** Altre sfide ricevute, oltre a quella in evidenza. */
  moreChallenges: number
  /** Altri scambi ricevuti, oltre a quello in evidenza. */
  moreTrades: number
}

const time = (iso: string | null) => (iso ? Date.parse(iso) : Number.POSITIVE_INFINITY)

/**
 * Sceglie la prossima mossa da "Ti aspettano" (`waiting` di `/api/home`), come fanno i giochi di
 * carte: in Home una sola azione in evidenza, le altre restano nelle loro sezioni con un numero.
 *
 * - Prima le sfide ricevute, perché portano a giocare: la più vecchia, che scade per prima.
 * - Senza sfide, lo scambio che scade per primo.
 * - I Rotoli da guardare non sono una mossa: stanno nello Storico (decisione dell'utente, 06/12).
 *
 * @param items Le voci di "Ti aspettano".
 * @returns La prossima mossa, o `null` se non c'è niente da fare.
 */
export function pickNextMove(items: WaitingItem[]): NextMove | null {
  const challenges = items
    .filter((i): i is ChallengeItem => i.kind === 'CHALLENGE_RECEIVED')
    .toSorted((a, b) => time(a.receivedAt) - time(b.receivedAt))
  const trades = items
    .filter((i): i is TradeItem => i.kind === 'TRADE_RECEIVED')
    .toSorted((a, b) => time(a.expiresAt) - time(b.expiresAt))

  const focus = challenges[0] ?? trades[0]
  if (!focus) return null
  const isChallenge = focus.kind === 'CHALLENGE_RECEIVED'
  return {
    focus,
    moreChallenges: challenges.length - (isChallenge ? 1 : 0),
    moreTrades: trades.length - (isChallenge ? 0 : 1),
  }
}
