import {
  keepPreviousData,
  queryOptions,
  useMutation,
  useQuery,
  useQueryClient,
  useSuspenseQuery,
} from '@tanstack/react-query'
import { BACKEND_READY, shouldUseMocks } from '@/config/env'
import { catalogQuery } from '@/features/cards/queries'
import {
  createDeck,
  deleteDeck,
  fetchDeck,
  fetchDecks,
  fetchCandidates,
  saveDeck,
  validateDeck,
  type DeckSaveBody,
} from '@/features/decks/api'
import type { DeckDto, DeckListDto } from '@/features/decks/dto'
import { playerSummaryQuery } from '@/features/player/queries'
import { toDeck } from '@/features/decks/dto'
import { DECK_SLOTS, type DeckSlot } from '@/features/decks/types'
import { useDebouncedValue } from '@/hooks/useDebouncedValue'
import type { Deck } from '@/features/decks/types'
import { usePlayerSummary } from '@/features/player/queries'

/** Chiave della cache dei mazzi: dopo un salvataggio si invalida tutto da qui. */
export const DECKS_KEY = ['decks'] as const

/** Elenco dei mazzi del giocatore autenticato. */
export const deckListQuery = queryOptions({
  queryKey: [...DECKS_KEY, 'list'],
  queryFn: ({ signal }) => fetchDecks(signal),
})

/** Elenco e limite dei mazzi, già caricati. */
export function useDeckList(): DeckListDto {
  return useSuspenseQuery(deckListQuery).data
}

/** Stato del Cielo in uso. */
export interface MyDeckState {
  /** Il Cielo; `null` finché arriva, se non c'è o se non si è potuto leggere. */
  deck: Deck | null
  /** Il giocatore ha un mazzo: si può sfidare e accettare anche prima che arrivino le carte. */
  deckId: number | null
  loading: boolean
  failed: boolean
}

/**
 * Il Cielo con cui giochi le sfide, con le carte del catalogo. Per il SAL è il primo mazzo del
 * giocatore (`deckIds` di `/players/me`): la scelta tra più Cieli arriva con la pagina Il tuo Cielo.
 *
 * Non sospende la pagina: le carte sono un'informazione in più, quindi se tardano o non arrivano
 * sfidare e accettare funzionano lo stesso.
 *
 * @returns Il Cielo, il suo id e lo stato della richiesta.
 */
export function useMyDeck(): MyDeckState {
  const queryClient = useQueryClient()
  const deckId = usePlayerSummary().deckIds[0] ?? null
  const query = useQuery({
    queryKey: [...DECKS_KEY, deckId],
    queryFn: async ({ signal }) => {
      const [catalog, dto] = await Promise.all([
        queryClient.ensureQueryData(catalogQuery),
        fetchDeck(deckId as number, signal),
      ])
      return toDeck(dto, catalog)
    },
    enabled: deckId !== null && (shouldUseMocks() || BACKEND_READY.myDeck),
  })
  return {
    deck: query.data ?? null,
    deckId,
    loading: query.isPending && query.fetchStatus !== 'idle',
    failed: query.isError,
  }
}

/**
 * Richiesta di un mazzo così come lo manda il backend, per comporlo (caselle e conteggi).
 *
 * @param id Mazzo.
 * @returns Le opzioni della richiesta.
 */
export const deckQuery = (id: number) =>
  queryOptions({
    queryKey: [...DECKS_KEY, 'raw', id],
    queryFn: ({ signal }) => fetchDeck(id, signal),
  })

/** Crea un Cielo e aggiorna le viste che dipendono dai mazzi del giocatore. */
export function useCreateDeck() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: createDeck,
    onSuccess: async (created) => {
      queryClient.setQueryData(deckQuery(created.id).queryKey, created)
      queryClient.setQueryData<DeckListDto>(deckListQuery.queryKey, (current) =>
        current
          ? {
              ...current,
              items: [
                {
                  id: created.id,
                  name: created.name,
                  valid: created.valid,
                  problemCount: created.problems.length,
                  updatedAt: created.updatedAt,
                },
                ...current.items.filter((item) => item.id !== created.id),
              ],
            }
          : current,
      )
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: DECKS_KEY }),
        queryClient.invalidateQueries({ queryKey: ['collection'] }),
        queryClient.invalidateQueries({ queryKey: playerSummaryQuery.queryKey }),
      ])
    },
    onError: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: deckListQuery.queryKey }),
        queryClient.invalidateQueries({ queryKey: playerSummaryQuery.queryKey }),
      ])
    },
  })
}

/**
 * Il mazzo da comporre, già pronto (la pagina aspetta con la Suspense).
 *
 * @param id Mazzo.
 * @returns Il mazzo come lo manda il backend.
 */
export function useDeckToEdit(id: number): DeckDto {
  return useSuspenseQuery(deckQuery(id)).data
}

/**
 * Salva un Cielo e poi riscarica quello che ne dipende: i mazzi (anche quello delle sfide), la
 * collezione (le carte "nel Cielo") e il giocatore.
 *
 * @param id Mazzo.
 * @returns La mutazione.
 */
export function useSaveDeck(id: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: DeckSaveBody) => saveDeck(id, body),
    onSuccess: async (saved) => {
      queryClient.setQueryData(deckQuery(id).queryKey, saved)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: DECKS_KEY }),
        queryClient.invalidateQueries({ queryKey: ['collection'] }),
        queryClient.invalidateQueries({ queryKey: playerSummaryQuery.queryKey }),
      ])
    },
  })
}

/**
 * Elimina un Cielo e riscarica l'elenco e il giocatore (che porta gli id dei suoi Cieli).
 *
 * @returns La mutazione: `mutate(deckId)`.
 */
export function useDeleteDeck() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: deleteDeck,
    // Si riscaricano solo l'elenco e il giocatore: il Cielo eliminato resta in cache finché la
    // pagina passa a un altro (riscaricarlo, o toglierlo mentre è aperto, darebbe 404)
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: deckListQuery.queryKey }),
        queryClient.invalidateQueries({ queryKey: playerSummaryQuery.queryKey }),
      ])
    },
  })
}

/** Pausa dopo un cambio prima di chiedere il controllo: più cambi di fila, una richiesta sola. */
const VALIDATE_DELAY_MS = 300

/**
 * Il controllo del Cielo mentre lo si compone (`POST /api/decks/validate`): parte poco dopo
 * l'ultimo cambio e, finché arriva il nuovo, resta l'esito di prima. Con il Cielo salvato e senza
 * modifiche non serve: l'esito è quello del Cielo salvato. Se l'engine non risponde (503) non si
 * riprova da soli: la pagina lo dice e non inventa un esito.
 *
 * @param body Nome e caselle del Cielo com'è adesso.
 * @param enabled Vero se ci sono modifiche (o è una bozza).
 * @returns La richiesta: esito, attesa, errore.
 */
export function useDeckValidation(body: DeckSaveBody, enabled: boolean) {
  const key = JSON.stringify(DECK_SLOTS.map((slot) => body.slots[slot] ?? null))
  const settled = useDebouncedValue(key, VALIDATE_DELAY_MS)
  return useQuery({
    queryKey: [...DECKS_KEY, 'validate', settled],
    queryFn: ({ signal }) => validateDeck(body, signal),
    enabled: enabled && settled === key,
    placeholderData: keepPreviousData,
    retry: false,
    staleTime: 60_000,
  })
}

/**
 * Le carte per una casella di un Cielo salvato (`GET /api/decks/{id}/candidates`), senza fermare
 * il selettore: finché non arrivano (o se l'engine non risponde) la lista c'è lo stesso, senza i
 * valori nel Cielo. Si riscaricano quando il Cielo viene salvato (chiave dei mazzi).
 *
 * @param deckId Cielo salvato; `null` per un Cielo nuovo, che non ha ancora candidati.
 * @param slot Casella aperta.
 * @returns La richiesta.
 */
export function useDeckCandidates(deckId: number | null, slot: DeckSlot | null) {
  return useQuery({
    queryKey: [...DECKS_KEY, 'candidates', deckId, slot],
    queryFn: ({ signal }) => fetchCandidates(deckId as number, slot as DeckSlot, signal),
    enabled: deckId !== null && slot !== null,
    retry: false,
    staleTime: 30_000,
  })
}
