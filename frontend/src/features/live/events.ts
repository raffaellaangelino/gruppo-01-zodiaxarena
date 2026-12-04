import type { QueryClient } from '@tanstack/react-query'
import { refreshChallenges } from '@/features/challenges/queries'
import { refreshFriends } from '@/features/friends/queries'
import { MISSIONS_KEY } from '@/features/missions/queries'
import { refreshNotifications } from '@/features/notifications/queries'
import { playerSummaryQuery } from '@/features/player/queries'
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

/** Missione completata: le missioni, il saldo (crediti nella barra) e la Home. */
const missions: Refresher = (queryClient) =>
  Promise.all([
    queryClient.invalidateQueries({ queryKey: MISSIONS_KEY }),
    queryClient.invalidateQueries({ queryKey: playerSummaryQuery.queryKey }),
    queryClient.invalidateQueries({ queryKey: ['home'] }),
  ])

/**
 * Sessioni chiuse dopo un cambio di password o di email (anche da un altro dispositivo). Lo
 * stream si chiude; basta una richiesta: se il token di questa scheda non vale più, il client
 * HTTP prova a rinnovarlo e, se non può, torna all'accesso. Chi ha fatto il cambio ha già una
 * sessione nuova e non si accorge di nulla.
 */
const sessionCheck: Refresher = (queryClient) =>
  queryClient.invalidateQueries({ queryKey: playerSummaryQuery.queryKey })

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
  NOTIFICATION_CREATED: refreshNotifications,
  MISSION_COMPLETED: missions,
  SESSION_REVOKED: sessionCheck,
}

/** Tutte le parti, una volta sola: dopo che lo stream è caduto, quello che si è perso. */
export const ALL_REFRESHERS: readonly Refresher[] = [...new Set(Object.values(REFRESHERS))]
