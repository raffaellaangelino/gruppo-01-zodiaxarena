import { shouldUseMocks } from '@/config/env'
import { request } from '@/lib/http'
import { mockResponse } from '@/mocks/mockResponse'
import { playersSearchMock, recentOpponentsMock } from '@/mocks/players'
import type { Faction } from '@/domain/game'
import type { PlayerSearchResult } from '@/features/players/types'

/** Risposta di `GET /api/players/search` (forma proposta al backend, contratto API §10.1). */
export interface PlayerSearchDto {
  items: { id: number; nickname: string; pendingChallengeId: number | null }[]
}

/** Lettere minime prima di cercare (contratto §10.1: "dal 3° carattere"). */
export const PLAYER_SEARCH_MIN_LENGTH = 3

/**
 * Cerca giocatori per nickname (senza distinguere maiuscole e minuscole, escluso chi cerca):
 * `GET /api/players/search?q=`. Va chiamata solo se l'endpoint esiste (`BACKEND_READY.playerSearch`)
 * o con i dati di esempio.
 *
 * @param query Testo scritto, almeno {@link PLAYER_SEARCH_MIN_LENGTH} caratteri.
 * @param signal Per annullare (ogni lettera nuova annulla la ricerca precedente).
 * @returns I giocatori trovati.
 */
export async function searchPlayers(
  query: string,
  signal?: AbortSignal,
): Promise<PlayerSearchResult[]> {
  const params = new URLSearchParams({ q: query })
  const { items } = shouldUseMocks()
    ? await mockResponse(playersSearchMock(query), signal)
    : await request<PlayerSearchDto>(`/players/search?${params}`, { signal })
  return items.map(({ id, nickname, pendingChallengeId }) => ({
    player: { id, nickname, faction: null, faced: false },
    pendingChallengeId,
  }))
}

/** Risposta di `GET /api/players/recent-opponents` (contratto API §10.2, forma annidata). */
export interface RecentOpponentsDto {
  items: {
    player: { id: number; nickname: string; faction: Faction | null; faced: boolean }
    pendingChallengeId: number | null
    isMe: boolean
  }[]
}

/**
 * Gli avversari con cui hai giocato, dal più recente, ognuno una volta (al massimo 10):
 * `GET /api/players/recent-opponents`. Diversa dalla ricerca: qui la Fazione si conosce.
 *
 * @param signal Per annullare la richiesta.
 * @returns Gli avversari.
 */
export async function fetchRecentOpponents(signal?: AbortSignal): Promise<PlayerSearchResult[]> {
  const { items } = shouldUseMocks()
    ? await mockResponse(recentOpponentsMock(), signal)
    : await request<RecentOpponentsDto>('/players/recent-opponents', { signal })
  return items.map(({ player, pendingChallengeId }) => ({ player, pendingChallengeId }))
}
