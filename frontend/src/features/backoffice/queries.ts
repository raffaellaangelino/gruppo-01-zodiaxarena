import { queryOptions, useMutation, useQueryClient, useSuspenseQuery } from '@tanstack/react-query'
import {
  createBackofficeCard,
  createBackofficeMission,
  deactivateBackofficeCard,
  deleteBackofficePack,
  fetchBackofficeCards,
  fetchBackofficeMissions,
  fetchBackofficePacks,
  restoreBackofficeCard,
  restoreBackofficePack,
  retireBackofficePack,
  saveBackofficePack,
  updateBackofficeCard,
  updateBackofficeMission,
  type BackofficeCardInput,
  type BackofficeCatalog,
  type BackofficeMission,
  type BackofficeMissionPatch,
  type BackofficePack,
  type BackofficePackInput,
} from '@/features/backoffice/api'
import { catalogQuery } from '@/features/cards/queries'
import { HOME_KEY } from '@/features/home/keys'
import { MISSIONS_KEY } from '@/features/missions/queries'
import { SHOP_KEY } from '@/features/shop/queries'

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

/** Chiave dei pacchetti del backoffice. */
export const BACKOFFICE_PACKS_KEY = ['backoffice', 'packs'] as const

/** Richiesta dei pacchetti del backoffice (in vendita e ritirati). */
export const backofficePacksQuery = queryOptions({
  queryKey: BACKOFFICE_PACKS_KEY,
  queryFn: ({ signal }) => fetchBackofficePacks(signal),
})

/** I pacchetti del backoffice, già pronti. */
export function useBackofficePacks(): BackofficePack[] {
  return useSuspenseQuery(backofficePacksQuery).data
}

/**
 * Salvare, ritirare, rimettere ed eliminare un pacchetto. Dopo, si riscaricano i pacchetti del
 * backoffice, il Negozio e la Home (che mostra quanti pacchetti puoi aprire).
 *
 * @returns Le mutazioni.
 */
export function useBackofficePackActions() {
  const queryClient = useQueryClient()
  const refresh = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: BACKOFFICE_PACKS_KEY }),
      queryClient.invalidateQueries({ queryKey: SHOP_KEY }),
      queryClient.invalidateQueries({ queryKey: HOME_KEY }),
    ])
  return {
    save: useMutation({
      mutationFn: ({ id, input }: { id: number | null; input: BackofficePackInput }) =>
        saveBackofficePack(id, input),
      onSuccess: refresh,
    }),
    retire: useMutation({ mutationFn: retireBackofficePack, onSuccess: refresh }),
    restore: useMutation({ mutationFn: restoreBackofficePack, onSuccess: refresh }),
    remove: useMutation({ mutationFn: deleteBackofficePack, onSuccess: refresh }),
  }
}

/** Chiave delle missioni del backoffice. */
export const BACKOFFICE_MISSIONS_KEY = ['backoffice', 'missions'] as const

/** Richiesta delle missioni del backoffice (attive e spente). */
export const backofficeMissionsQuery = queryOptions({
  queryKey: BACKOFFICE_MISSIONS_KEY,
  queryFn: ({ signal }) => fetchBackofficeMissions(signal),
})

/** Le missioni del backoffice, già pronte. */
export function useBackofficeMissions(): BackofficeMission[] {
  return useSuspenseQuery(backofficeMissionsQuery).data
}

/**
 * Creare una missione, accenderla o spegnerla, cambiarne le date. Dopo, si riscaricano le missioni
 * del backoffice, quelle del giocatore e la Home (missioni del giorno).
 *
 * @returns Le mutazioni.
 */
export function useBackofficeMissionActions() {
  const queryClient = useQueryClient()
  const refresh = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: BACKOFFICE_MISSIONS_KEY }),
      queryClient.invalidateQueries({ queryKey: MISSIONS_KEY }),
      queryClient.invalidateQueries({ queryKey: HOME_KEY }),
    ])
  return {
    create: useMutation({ mutationFn: createBackofficeMission, onSuccess: refresh }),
    update: useMutation({
      mutationFn: ({ id, patch }: { id: number; patch: BackofficeMissionPatch }) =>
        updateBackofficeMission(id, patch),
      onSuccess: refresh,
    }),
  }
}
