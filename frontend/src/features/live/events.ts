import type { QueryClient } from '@tanstack/react-query'
import { refreshChallenges } from '@/features/challenges/queries'
import { refreshFriends } from '@/features/friends/queries'
import { refreshTrades } from '@/features/trades/queries'

/** Percorso dello stream (contratto API §13.3): uno solo per tutti gli eventi del giocatore. */
export const EVENTS_PATH = '/challenges/events'

/** Riscarica una parte dei dati. */
export type Refresher = (queryClient: QueryClient) => Promise<unknown>

/** Sfide: le liste, il riepilogo (contatore della barra) e la Home. */
const challenges: Refresher = (queryClient) =>
  Promise.all([
    refreshChallenges(queryClient),
    queryClient.invalidateQueries({ queryKey: ['home'] }),
  ])

/**
 * Cosa riscaricare per ogni evento del backend. L'evento dice solo che qualcosa è cambiato:
 * i dati veri arrivano dalle solite API, che restano la fonte. Gli eventi sconosciuti si ignorano.
 */
export const REFRESHERS: Readonly<Record<string, Refresher>> = {
  CHALLENGE_RECEIVED: challenges,
  CHALLENGE_STATUS_CHANGED: challenges,
  MATCH_READY: challenges,
  MATCH_FAILED: challenges,
  TRADE_RECEIVED: refreshTrades,
  TRADE_STATUS_CHANGED: refreshTrades,
  'friend-request-received': refreshFriends,
  'friend-request-accepted': refreshFriends,
  'friend-request-declined': refreshFriends,
  'friend-request-withdrawn': refreshFriends,
}

/** Tutte le parti, una volta sola: dopo che lo stream è caduto, quello che si è perso. */
export const ALL_REFRESHERS: readonly Refresher[] = [...new Set(Object.values(REFRESHERS))]
