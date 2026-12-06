import { queryOptions, useSuspenseQuery, type QueryClient } from '@tanstack/react-query'
import { fetchChallenges } from '@/features/challenges/api'
import type { Challenge, ChallengeBox } from '@/features/challenges/types'
import { HOME_KEY } from '@/features/home/keys'
import { MATCH_HISTORY_KEY } from '@/features/matches/keys'
import { MISSIONS_KEY } from '@/features/missions/queries'
import { playerSummaryQuery } from '@/features/player/queries'
import { RECENT_OPPONENTS_KEY } from '@/features/players/queries'
import { pollInterval } from '@/features/live/liveStatus'

/** Chiave comune delle sfide: basta invalidarla per riscaricare entrambe le liste. */
export const CHALLENGES_KEY = ['challenges'] as const

/**
 * Riscarica tutto quello che dipende dalle sfide: le due liste, il riepilogo del giocatore (da
 * cui la barra legge il contatore delle sfide da giocare e i crediti vinti), le missioni e la Home
 * ("Ti aspettano", sfide premiate), lo storico e gli avversari recenti. Da
 * chiamare dopo ogni azione su una sfida (lancio, rifiuto, ritiro, accettazione, partita vista).
 *
 * @param queryClient Cache delle richieste.
 * @returns Quando i dati sono di nuovo aggiornati.
 */
export async function refreshChallenges(queryClient: QueryClient): Promise<void> {
  await Promise.all([
    queryClient.invalidateQueries({ queryKey: CHALLENGES_KEY }),
    queryClient.invalidateQueries({ queryKey: playerSummaryQuery.queryKey }),
    // I progressi delle missioni avanzano con le sfide giocate e i Rotoli visti
    queryClient.invalidateQueries({ queryKey: MISSIONS_KEY }),
    queryClient.invalidateQueries({ queryKey: HOME_KEY }),
    // Lo storico e gli avversari recenti cambiano con ogni partita giocata o vista
    queryClient.invalidateQueries({ queryKey: MATCH_HISTORY_KEY }),
    queryClient.invalidateQueries({ queryKey: RECENT_OPPONENTS_KEY }),
  ])
}

/**
 * Richiesta di una lista di sfide.
 *
 * @param box `TO_PLAY` (da giocare) o `SENT` (inviate).
 * @returns Le opzioni della richiesta.
 */
export const challengesQuery = (box: ChallengeBox) =>
  queryOptions({
    queryKey: [...CHALLENGES_KEY, box],
    queryFn: ({ signal }) => fetchChallenges(box, signal),
    // Con gli eventi in tempo reale basta un controllo di sicurezza (`liveStatus`)
    refetchInterval: pollInterval,
  })

/**
 * Una lista di sfide, già pronta (la pagina aspetta con la Suspense del guscio).
 *
 * @param box Quale lista.
 * @returns Le sfide.
 */
export function useChallenges(box: ChallengeBox): Challenge[] {
  return useSuspenseQuery(challengesQuery(box)).data
}
