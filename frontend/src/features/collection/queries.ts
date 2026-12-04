import { queryOptions, useMutation, useQueryClient, useSuspenseQuery } from '@tanstack/react-query'
import { useMemo } from 'react'
import { useCatalog } from '@/features/cards/queries'
import { fetchCollection, recycleCopies } from '@/features/collection/api'
import { playerSummaryQuery } from '@/features/player/queries'
import { toEntries } from '@/features/collection/album'
import type { Collection, CollectionEntry } from '@/features/collection/types'
import { HOME_KEY } from '@/features/home/keys'

/** Richiesta della collezione. Cambia quando arrivano carte (pacchetti, scambi): la si riscarica entrando. */
export const collectionQuery = queryOptions({
  queryKey: ['collection'],
  queryFn: ({ signal }) => fetchCollection(signal),
})

/**
 * La collezione, già pronta (la pagina aspetta con la Suspense).
 *
 * @returns La collezione.
 */
export function useCollection(): Collection {
  return useSuspenseQuery(collectionQuery).data
}

/**
 * Tutte le posizioni dell'album: ogni carta del catalogo con quello che il giocatore ne possiede.
 *
 * @returns Le posizioni nell'ordine del catalogo e la collezione.
 */
export function useCollectionEntries(): { entries: CollectionEntry[]; collection: Collection } {
  const { cards } = useCatalog()
  const collection = useCollection()
  const entries = useMemo(() => toEntries(cards, collection), [cards, collection])
  return { entries, collection }
}

/**
 * Riciclare copie (finestra "Ricicla i doppioni", riepilogo dell'apertura). Dopo, il saldo nella
 * barra segue la risposta e si riscaricano collezione, Negozio e scambi (uno scambio aperto con
 * una copia riciclata può non essere più valido).
 *
 * @returns La mutazione: `mutate(items)`.
 */
export function useRecycle() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: recycleCopies,
    onSuccess: (result) => {
      queryClient.setQueryData(playerSummaryQuery.queryKey, (player) =>
        player ? { ...player, credits: result.balance } : player,
      )
      void queryClient.invalidateQueries({ queryKey: collectionQuery.queryKey })
      void queryClient.invalidateQueries({ queryKey: ['shop'] })
      void queryClient.invalidateQueries({ queryKey: ['trades'] })
      // Saldo (pacchetti acquistabili) e scambi annullati nella Home
      void queryClient.invalidateQueries({ queryKey: HOME_KEY })
    },
  })
}
