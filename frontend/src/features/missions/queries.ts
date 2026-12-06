import { queryOptions, useSuspenseQuery } from '@tanstack/react-query'
import { fetchMissions, type MissionsBoard } from '@/features/missions/api'
import { fetchNatalDeck } from '@/features/missions/natal'

/**
 * Chiave delle missioni. Si riscaricano dopo ogni sfida giocata e ogni Rotolo visto
 * (`refreshChallenges`) e quando ne completi una (evento `MISSION_COMPLETED`, `features/live`).
 */
export const MISSIONS_KEY = ['missions'] as const

/** Richiesta della bacheca delle missioni. */
export const missionsQuery = queryOptions({
  queryKey: MISSIONS_KEY,
  queryFn: ({ signal }) => fetchMissions(signal),
})

/** La bacheca, già pronta (la pagina aspetta con la Suspense del guscio). */
export function useMissions(): { board: MissionsBoard; updatedAt: number } {
  const query = useSuspenseQuery(missionsQuery)
  return { board: query.data, updatedAt: query.dataUpdatedAt }
}

/**
 * Chiave del mazzo natale: sta sotto le missioni, così si riscarica con loro (dopo ogni sfida, ogni
 * missione completata e il premio del mazzo natale). Le carte possedute cambiano anche con
 * pacchetti e scambi: la pagina lo richiede a ogni apertura.
 */
export const NATAL_KEY = [...MISSIONS_KEY, 'natal'] as const

/** Richiesta del mazzo natale. */
export const natalDeckQuery = queryOptions({
  queryKey: NATAL_KEY,
  queryFn: ({ signal }) => fetchNatalDeck(signal),
})
