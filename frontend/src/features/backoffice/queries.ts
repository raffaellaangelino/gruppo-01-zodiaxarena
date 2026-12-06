import { queryOptions, useMutation, useQueryClient, useSuspenseQuery } from '@tanstack/react-query'
import {
  createBackofficeCard,
  deactivateBackofficeCard,
  fetchBackofficeCards,
  restoreBackofficeCard,
  updateBackofficeCard,
  type BackofficeCardInput,
  type BackofficeCatalog,
} from '@/features/backoffice/api'
import { catalogQuery } from '@/features/cards/queries'

/** Chiave delle carte del backoffice. */
export const BACKOFFICE_CARDS_KEY = ['backoffice', 'cards'] as const

/** Richiesta del catalogo del backoffice (carte attive e tolte). */
export const backofficeCardsQuery = queryOptions({
  queryKey: BACKOFFICE_CARDS_KEY,
  queryFn: ({ signal }) => fetchBackofficeCards(signal),
})

/** Il catalogo del backoffice, già pronto (la pagina aspetta con la Suspense del guscio). */
export function useBackofficeCards(): BackofficeCatalog {
  return useSuspenseQuery(backofficeCardsQuery).data
}

/**
 * Salvare, togliere e rimettere una carta. Dopo, si riscaricano il catalogo del backoffice e
 * quello del gioco (che altrimenti resta in memoria per tutta la sessione).
 *
 * @returns Le mutazioni.
 */
export function useBackofficeCardActions() {
  const queryClient = useQueryClient()
  const refresh = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: BACKOFFICE_CARDS_KEY }),
      queryClient.invalidateQueries({ queryKey: catalogQuery.queryKey }),
    ])
  return {
    save: useMutation({
      mutationFn: ({ id, input }: { id: number | null; input: BackofficeCardInput }) =>
        id === null ? createBackofficeCard(input) : updateBackofficeCard(id, input),
      onSuccess: refresh,
    }),
    deactivate: useMutation({ mutationFn: deactivateBackofficeCard, onSuccess: refresh }),
    restore: useMutation({ mutationFn: restoreBackofficeCard, onSuccess: refresh }),
  }
}
