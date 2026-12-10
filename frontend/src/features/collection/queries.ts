import {
  queryOptions,
  useMutation,
  useQuery,
  useQueryClient,
  useSuspenseQueries,
  useSuspenseQuery,
} from '@tanstack/react-query'
import { useMemo } from 'react'
import { catalogQuery } from '@/features/cards/queries'
import { shouldUseMocks } from '@/config/env'
import {
  fetchCardDetail,
  fetchCollection,
  markCardsSeen,
  recycleCopies,
} from '@/features/collection/api'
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
  const [
    {
      data: { cards },
    },
    { data: collection },
  ] = useSuspenseQueries({
    queries: [catalogQuery, collectionQuery],
  })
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

/**
 * Il dettaglio di una carta dal backend, senza fermare la finestra: finché non arriva (o se non
 * risponde) si vede quello che dà il catalogo.
 *
 * @param cardId Carta aperta.
 * @returns La richiesta.
 */
export function useCardDetail(cardId: number) {
  return useQuery({
    queryKey: ['cards', 'detail', cardId],
    queryFn: ({ signal }) => fetchCardDetail(cardId, signal),
    enabled: !shouldUseMocks(),
    retry: false,
    staleTime: 30_000,
  })
}

/**
 * Togliere "Nuova" a una carta appena vista: lo si dice al backend e la collezione in memoria
 * si aggiorna subito, senza riscaricarla. Se la chiamata non riesce la carta resta "Nuova":
 * nessun danno, si segnerà la prossima volta.
 *
 * @returns La funzione da chiamare con la carta.
 */
export function useMarkSeen() {
  const queryClient = useQueryClient()
  const mutation = useMutation({
    mutationFn: (cardId: number) => markCardsSeen([cardId]),
    onSuccess: (_, cardId) =>
      queryClient.setQueryData(collectionQuery.queryKey, (collection) => {
        const card = collection?.owned.get(cardId)
        if (!collection || !card) return collection
        const owned = new Map(collection.owned)
        owned.set(cardId, { ...card, isNew: false })
        return { ...collection, owned }
      }),
  })
  return mutation.mutate
}
