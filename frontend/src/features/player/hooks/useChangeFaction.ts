import { useMutation, useQueryClient } from '@tanstack/react-query'
import type { GodCode } from '@/domain/game'
import { DECKS_KEY } from '@/features/decks/queries'
import { HOME_KEY } from '@/features/home/keys'
import { chooseInitialFaction } from '@/features/onboarding/api'
import { myFactionQuery, myProfileQuery, playerSummaryQuery } from '@/features/player/queries'
import { ApiError } from '@/lib/http'

/**
 * Cambiare Fazione alla luna piena: lo stesso `PUT /api/players/me/faction` della prima scelta
 * (§11.3). A cambio fatto la barra prende subito il nuovo Dio e si riscaricano ciò che dipende
 * dalla Fazione: la finestra (ora "già cambiata"), il profilo, la Home e i Cieli (i bonus delle
 * creature). Se la finestra si è chiusa nel frattempo o la Fazione era già stata cambiata (409),
 * si riscarica lo stato e la pagina mostra com'è adesso.
 *
 * @returns La mutazione: `mutate(god)`.
 */
export function useChangeFaction() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (god: GodCode) => chooseInitialFaction(god),
    onSuccess: (player) => {
      queryClient.setQueryData(playerSummaryQuery.queryKey, player)
      void queryClient.invalidateQueries({ queryKey: myFactionQuery.queryKey })
      void queryClient.invalidateQueries({ queryKey: myProfileQuery.queryKey })
      void queryClient.invalidateQueries({ queryKey: HOME_KEY })
      void queryClient.invalidateQueries({ queryKey: DECKS_KEY })
    },
    onError: (error) => {
      if (error instanceof ApiError && error.status === 409) {
        void queryClient.invalidateQueries({ queryKey: myFactionQuery.queryKey })
      }
    },
  })
}
