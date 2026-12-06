import { shouldUseMocks } from '@/config/env'
import type { Faction, PlayerRef } from '@/domain/game'
import type { EndReason, MatchOutcome } from '@/features/matches/types'
import { request } from '@/lib/http'
import { matchHistoryMock } from '@/mocks/matchHistory'
import { mockResponse } from '@/mocks/mockResponse'

/**
 * Una partita nello storico (`GET /api/matches`, contratto API §8.1), dal punto di vista di chi
 * guarda. Finché non l'ha vista, esito, motivo, PV e round sono `null`: lo storico non li svela.
 */
export interface MatchHistoryItem {
  /** Id della partita (per aprire il Rotolo). */
  id: number
  playedAt: string
  /** L'avversario, con la sua Fazione: nello storico l'hai sempre già affrontato. */
  opponent: PlayerRef
  seen: boolean
  result: MatchOutcome | null
  endReason: EndReason | null
  finalHp: { me: number; opponent: number } | null
  rounds: number | null
}

/** Una pagina dello storico; `nextCursor` è `null` all'ultima. */
export interface MatchHistoryPage {
  items: MatchHistoryItem[]
  nextCursor: string | null
}

/** I filtri dello storico: esito e avversario, entrambi facoltativi. */
export interface MatchHistoryFilters {
  result: MatchOutcome | null
  opponentId: number | null
}

/** Partite per pagina (il backend accetta da 1 a 50; 20 è il suo valore di partenza). */
const PAGE_SIZE = 20

/** Un giocatore come lo manda lo storico (`PlayerRefDto`, completo). */
interface PlayerRefDto {
  id: number
  nickname: string
  faction: Faction | null
  faced: boolean
}

/** Risposta di `GET /api/matches`. */
export interface MatchHistoryDto {
  items: (Omit<MatchHistoryItem, 'opponent'> & { opponent: PlayerRefDto })[]
  nextCursor: string | null
}

/**
 * Una pagina dello storico delle partite: `GET /api/matches` (§8.1), dalla più recente.
 *
 * @param filters Esito e avversario.
 * @param cursor `nextCursor` della pagina precedente, oppure `null` per la prima.
 * @param signal Per annullare la richiesta.
 * @returns La pagina.
 */
export async function fetchMatchHistory(
  filters: MatchHistoryFilters,
  cursor: string | null,
  signal?: AbortSignal,
): Promise<MatchHistoryPage> {
  const params = new URLSearchParams({ limit: String(PAGE_SIZE) })
  if (filters.result) params.set('result', filters.result)
  if (filters.opponentId !== null) params.set('opponentId', String(filters.opponentId))
  if (cursor) params.set('cursor', cursor)
  const dto = shouldUseMocks()
    ? await mockResponse(matchHistoryMock(filters), signal)
    : await request<MatchHistoryDto>(`/matches?${params}`, { signal })
  return {
    items: dto.items.map((item) => ({
      ...item,
      opponent: {
        id: item.opponent.id,
        nickname: item.opponent.nickname,
        faction: item.opponent.faction,
        faced: item.opponent.faced,
      },
    })),
    nextCursor: dto.nextCursor,
  }
}
