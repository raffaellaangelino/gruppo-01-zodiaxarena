import { shouldUseMocks } from '@/config/env'
import { request } from '@/lib/http'
import { collectionMock } from '@/mocks/collection'
import { mockResponse } from '@/mocks/mockResponse'
import { toCollection, type CollectionDto } from '@/features/collection/dto'
import type { Collection } from '@/features/collection/types'

/**
 * Le carte del giocatore: `GET /api/collection` (contratto API §4.2).
 * Con i dati di esempio attivi risponde con una collezione di esempio.
 *
 * @param signal Per annullare la richiesta.
 * @returns La collezione.
 */
export async function fetchCollection(signal?: AbortSignal): Promise<Collection> {
  const dto = shouldUseMocks()
    ? await mockResponse(collectionMock(), signal)
    : await request<CollectionDto>('/collection', { signal })
  return toCollection(dto)
}

/** Esito di un riciclo (contratto §4.4). */
export interface RecycleResult {
  creditsGained: number
  balance: number
  /** Scambi aperti che contenevano una copia riciclata: ora non sono più validi. */
  invalidatedTrades: number[]
}

/**
 * Ricicla delle copie: `POST /api/collection/recycle` (contratto §4.4). Il server non ricicla mai
 * l'ultima copia né una copia nel Cielo: se una voce non si può riciclare, non ricicla niente.
 *
 * @param items Carte e copie da riciclare.
 * @returns Crediti guadagnati, nuovo saldo, scambi diventati non validi.
 * @throws {ApiError} 422 `CANNOT_RECYCLE_LAST_COPY` o simili, 0 se il server non risponde.
 */
export async function recycleCopies(
  items: { cardId: number; quantity: number }[],
): Promise<RecycleResult> {
  return request<RecycleResult>('/collection/recycle', { method: 'POST', body: { items } })
}

/** Il dettaglio di una carta (`GET /api/cards/{id}/detail`, B16): le parti calcolate dal backend. */
export interface CardDetailDto {
  element: {
    /** L'elemento che batte e quello da cui è battuto. */
    beats: string
    beatenBy: string
    /** Codice dell'abilità dell'elemento (`FIRE_ATK_1`, `WATER_DEF_1`, …). */
    ability: string
  }
  owned: {
    quantity: number
    inDeck: boolean
    /** Copie riciclabili adesso: mai l'ultima, mai una copia nel Cielo. */
    recyclableCopies: number
    recycleValueEach: number
  }
  howToObtain: {
    /** Pacchetti in vendita che possono farla uscire, in ordine di vetrina. */
    packs: string[]
    /** Probabilità che una Stella sia della rarità della carta (la più alta tra i pacchetti). */
    starOdds: number | null
  }
}

/**
 * Il dettaglio di una carta: ciclo degli elementi, abilità, copie e riciclo, come ottenerla.
 *
 * @param cardId Carta del catalogo.
 * @param signal Per annullare la richiesta.
 * @returns Il dettaglio (la carta stessa resta quella del catalogo).
 */
export async function fetchCardDetail(
  cardId: number,
  signal?: AbortSignal,
): Promise<CardDetailDto> {
  return request<CardDetailDto>(`/cards/${cardId}/detail`, { signal })
}

/**
 * Segna delle carte come viste: `POST /api/collection/seen` (B15), toglie il segno "Nuova".
 * Idempotente; carte non tue o già viste si ignorano.
 *
 * @param cardIds Carte viste.
 */
export async function markCardsSeen(cardIds: number[]): Promise<void> {
  if (shouldUseMocks()) return
  await request<void>('/collection/seen', { method: 'POST', body: { cardIds } })
}
