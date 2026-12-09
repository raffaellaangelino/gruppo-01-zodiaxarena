import { queryOptions, useMutation, useQueryClient, useSuspenseQuery } from '@tanstack/react-query'
import { fetchPlayerSummary } from '@/features/player/api'
import { fetchFactions, fetchMyFaction } from '@/features/player/faction'
import {
  fetchMyProfile,
  fetchPublicProfile,
  saveShowcase,
  type PublicProfile,
} from '@/features/player/profile'
import { ApiError } from '@/lib/http'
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

/** Il tuo profilo: si riscarica ogni volta che la pagina si apre (statistiche, vetrina). */
export const myProfileQuery = queryOptions({
  queryKey: ['player', 'profile'],
  queryFn: ({ signal }) => fetchMyProfile(signal),
})

/**
 * Il profilo pubblico di un giocatore. Un nickname che non esiste dà `null` (404): la pagina
 * lo dice, non è un errore da riprovare.
 *
 * @param nickname Nickname, senza distinguere le maiuscole.
 * @returns Le opzioni della richiesta.
 */
export const publicProfileQuery = (nickname: string) =>
  queryOptions({
    queryKey: ['players', 'profile', nickname.toLowerCase()],
    queryFn: async ({ signal }): Promise<PublicProfile | null> => {
      try {
        return await fetchPublicProfile(nickname, signal)
      } catch (error) {
        if (error instanceof ApiError && error.status === 404) return null
        throw error
      }
    },
  })

/**
 * Salvataggio della vetrina: a salvataggio riuscito il profilo in memoria prende le carte
 * salvate, senza riscaricarlo.
 *
 * @returns La mutazione: `mutate(cardIds)`.
 */
export function useSaveShowcase() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: saveShowcase,
    onSuccess: (showcase) =>
      queryClient.setQueryData(myProfileQuery.queryKey, (profile) =>
        profile ? { ...profile, showcase } : profile,
      ),
  })
}

/** I quattro Dei con i loro bonus: cambiano di rado, si scaricano una volta per sessione. */
export const factionsQuery = queryOptions({
  queryKey: ['factions'],
  queryFn: ({ signal }) => fetchFactions(signal),
  staleTime: Infinity,
})

/** La tua Fazione e la finestra della luna piena: si riscarica a ogni apertura della pagina. */
export const myFactionQuery = queryOptions({
  queryKey: ['player', 'faction'],
  queryFn: ({ signal }) => fetchMyFaction(signal),
})
