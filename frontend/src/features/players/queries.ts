import { queryOptions, useQuery } from '@tanstack/react-query'
import { fetchRecentOpponents } from '@/features/players/api'
import type { PlayerSearchResult } from '@/features/players/types'

/** Chiave degli avversari recenti: cambia dopo ogni partita (`refreshChallenges`). */
export const RECENT_OPPONENTS_KEY = ['players', 'recent-opponents'] as const

/** Richiesta degli avversari recenti (`GET /api/players/recent-opponents`). */
export const recentOpponentsQuery = queryOptions({
  queryKey: RECENT_OPPONENTS_KEY,
  queryFn: ({ signal }) => fetchRecentOpponents(signal),
})

/**
 * Gli avversari recenti, senza fermare la pagina: finché non arrivano (o se non rispondono)
 * l'elenco è vuoto e chi lo usa fa a meno di loro.
 *
 * @returns Gli avversari, dal più recente.
 */
export function useRecentOpponents(): PlayerSearchResult[] {
  return useQuery(recentOpponentsQuery).data ?? []
}
