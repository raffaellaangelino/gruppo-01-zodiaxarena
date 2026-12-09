import { queryOptions, useSuspenseQuery, type QueryClient } from '@tanstack/react-query'
import { fetchFriendRequests, fetchFriends } from '@/features/friends/api'
import type { Friend, FriendRequest, FriendRequestBox } from '@/features/friends/types'
import { pollInterval } from '@/features/live/liveStatus'

/** Chiave comune: invalidarla riscarica amici e richieste. */
export const FRIENDS_KEY = ['friends'] as const

/**
 * Riscarica amici e richieste. Da chiamare dopo ogni azione (anche quando non è riuscita: la
 * pagina deve mostrare com'è adesso).
 *
 * @param queryClient Cache delle richieste.
 */
export function refreshFriends(queryClient: QueryClient): Promise<void> {
  return queryClient.invalidateQueries({ queryKey: FRIENDS_KEY })
}

/** Richiesta della lista amici. */
export const friendsQuery = queryOptions({
  queryKey: [...FRIENDS_KEY, 'list'],
  queryFn: ({ signal }) => fetchFriends(signal),
  // Con gli eventi in tempo reale basta un controllo di sicurezza (`liveStatus`)
  refetchInterval: pollInterval,
})

/**
 * Richiesta di una lista di richieste d'amicizia.
 *
 * @param box Ricevute o inviate.
 * @returns Le opzioni della richiesta.
 */
export const friendRequestsQuery = (box: FriendRequestBox) =>
  queryOptions({
    queryKey: [...FRIENDS_KEY, 'requests', box],
    queryFn: ({ signal }) => fetchFriendRequests(box, signal),
    // Con gli eventi in tempo reale basta un controllo di sicurezza (`liveStatus`)
    refetchInterval: pollInterval,
  })

/** I tuoi amici, già pronti (la pagina aspetta con la Suspense del guscio). */
export function useFriends(): Friend[] {
  return useSuspenseQuery(friendsQuery).data
}

/**
 * Le richieste d'amicizia in attesa di una lista.
 *
 * @param box Ricevute o inviate.
 * @returns Le richieste.
 */
export function useFriendRequests(box: FriendRequestBox): FriendRequest[] {
  return useSuspenseQuery(friendRequestsQuery(box)).data
}
