import { queryOptions, useSuspenseQuery } from '@tanstack/react-query'
import { fetchPlayerSummary } from '@/features/player/api'
import { pollInterval } from '@/features/live/liveStatus'

/**
 * Richiesta del riepilogo del giocatore: chiave della cache e funzione, in un posto solo.
 * La usano sia il caricamento iniziale (`BootGate`) sia le pagine.
 */
export const playerSummaryQuery = queryOptions({
  queryKey: ['player', 'summary'],
  queryFn: ({ signal }) => fetchPlayerSummary(signal),
  // I contatori della barra (sfide arrivate nel frattempo): li aggiornano gli eventi in tempo
  // reale; il controllo periodico resta per sicurezza (`liveStatus`). Come le liste delle sfide.
  refetchInterval: pollInterval,
})

/**
 * Riepilogo del giocatore (crediti, Fazione, contatori), già pronto: lo carica `BootGate`
 * prima di mostrare le pagine, quindi qui non c'è mai uno stato "in arrivo".
 *
 * @returns Il riepilogo.
 */
export function usePlayerSummary() {
  return useSuspenseQuery(playerSummaryQuery).data
}
