import { queryOptions, useSuspenseQuery } from '@tanstack/react-query'
import { fetchMissions, type MissionsBoard } from '@/features/missions/api'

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
