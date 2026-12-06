import type { MatchHistoryDto, MatchHistoryFilters } from '@/features/matches/history'
import { daysFromNow } from '@/mocks/time'

const ORIONE = {
  id: 43,
  nickname: 'Orione',
  faction: { god: 'DEMETRA', element: 'EARTH' },
  faced: true,
} as const
const SIRIO = {
  id: 46,
  nickname: 'Sirio',
  faction: { god: 'ERA', element: 'AIR' },
  faced: true,
} as const
const MAIA = {
  id: 42,
  nickname: 'Maia',
  faction: { god: 'POSEIDONE', element: 'WATER' },
  faced: true,
} as const

type Item = MatchHistoryDto['items'][number]

const played = (
  id: number,
  days: number,
  opponent: Item['opponent'],
  result: 'WIN' | 'LOSS' | 'DRAW',
  endReason: 'KO' | 'DECKS_EXHAUSTED' | 'ROUND_LIMIT',
  me: number,
  them: number,
  rounds: number,
): Item => ({
  id,
  playedAt: daysFromNow(-days),
  opponent,
  seen: true,
  result,
  endReason,
  finalHp: { me, opponent: them },
  rounds,
})

/** Storico di esempio, con gli stessi avversari delle tavole: una da vedere e alcune viste. */
const ITEMS: Item[] = [
  {
    id: 88,
    playedAt: daysFromNow(0),
    opponent: ORIONE,
    seen: false,
    result: null,
    endReason: null,
    finalHp: null,
    rounds: null,
  },
  played(87, 1, SIRIO, 'WIN', 'KO', 6, 0, 7),
  played(86, 2, ORIONE, 'WIN', 'DECKS_EXHAUSTED', 4, 2, 11),
  played(85, 3, MAIA, 'DRAW', 'ROUND_LIMIT', 3, 3, 30),
  played(84, 4, SIRIO, 'LOSS', 'KO', 0, 3, 5),
]

/**
 * Storico di esempio con i filtri del backend (anche l'esito vale sulle partite da vedere).
 *
 * @param filters Esito e avversario.
 * @returns Una sola pagina.
 */
export function matchHistoryMock(filters: MatchHistoryFilters): MatchHistoryDto {
  // L'esito vero delle partite da vedere: il backend filtra anche su quelle
  const hidden: Record<number, string> = { 88: 'WIN' }
  return {
    items: ITEMS.filter(
      (m) =>
        (filters.result === null || (m.result ?? hidden[m.id]) === filters.result) &&
        (filters.opponentId === null || m.opponent.id === filters.opponentId),
    ),
    nextCursor: null,
  }
}
