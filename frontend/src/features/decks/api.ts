import { shouldUseMocks } from '@/config/env'
import { request } from '@/lib/http'
import { createDeckMock, deckListMock, deckMock, saveDeckMock } from '@/mocks/decks'
import { mockResponse } from '@/mocks/mockResponse'
import type { DeckDto, DeckListDto, EffectiveStatsDto } from '@/features/decks/dto'
import type { DeckSlot } from '@/features/decks/types'

/** Mazzi del giocatore autenticato, con il limite di creazione del backend. */
export async function fetchDecks(signal?: AbortSignal): Promise<DeckListDto> {
  if (shouldUseMocks()) return mockResponse(deckListMock(), signal)
  return request<DeckListDto>('/decks', { signal })
}

/**
 * Un mazzo del giocatore: `GET /api/decks/{id}` (contratto API §5.1, con più mazzi per giocatore).
 * Con i dati di esempio attivi risponde con il Cielo di esempio.
 *
 * @param id Mazzo.
 * @param signal Per annullare la richiesta.
 * @returns Il mazzo come lo manda il backend.
 * @throws {import('@/lib/http').ApiError} 404 se il mazzo non esiste o è di un altro giocatore.
 */
export async function fetchDeck(id: number, signal?: AbortSignal): Promise<DeckDto> {
  if (shouldUseMocks()) return mockResponse(deckMock(id), signal)
  return request<DeckDto>(`/decks/${id}`, { signal })
}

/** Cosa si salva di un Cielo: il nome e la carta di ogni casella (`null` = vuota). */
export interface DeckSaveBody {
  name: string
  slots: Record<DeckSlot, number | null>
}

/** Crea un mazzo (anche incompleto) del giocatore autenticato. */
export async function createDeck(body: DeckSaveBody): Promise<DeckDto> {
  if (shouldUseMocks()) return mockResponse(createDeckMock(body))
  return request<DeckDto>('/decks', { method: 'POST', body })
}

/**
 * Salva un Cielo: `PUT /api/decks/{id}` (contratto API §5.2). Si può salvare anche incompleto: è
 * una bozza. Il backend rifiuta le carte che il giocatore non possiede.
 *
 * @param id Mazzo.
 * @param body Nome e caselle.
 * @returns Il mazzo salvato, come lo manda il backend.
 * @throws {import('@/lib/http').ApiError} 422 `CARD_NOT_OWNED`, 404 se il mazzo non è suo.
 */
export async function saveDeck(id: number, body: DeckSaveBody): Promise<DeckDto> {
  if (shouldUseMocks()) return mockResponse(saveDeckMock(id, body))
  return request<DeckDto>(`/decks/${id}`, { method: 'PUT', body })
}

/**
 * Elimina un Cielo: `DELETE /api/decks/{id}`. Le carte restano nella collezione.
 *
 * @param id Mazzo.
 * @throws {import('@/lib/http').ApiError} 409 `LAST_DECK` se è l'unico Cielo del giocatore.
 */
export async function deleteDeck(id: number): Promise<void> {
  if (shouldUseMocks()) return mockResponse(undefined)
  await request<void>(`/decks/${id}`, { method: 'DELETE' })
}

/** Esito del controllo di un Cielo (`POST /api/decks/validate`): come `GET`, senza salvare. */
export interface DeckValidationDto {
  valid: boolean
  problems: DeckDto['problems']
  elementBalance: Record<string, number>
}

/**
 * Controlla un Cielo senza salvarlo: `POST /api/decks/validate` (§5.4). Stessa richiesta del
 * salvataggio; le regole le applica l'engine, il frontend non ricalcola la validità.
 *
 * @param body Nome e caselle del Cielo com'è adesso.
 * @param signal Per annullare (ogni cambio annulla il controllo precedente).
 * @returns Valido o no, i problemi (anche V1, Fazione mancante) e l'equilibrio degli elementi.
 * @throws {import('@/lib/http').ApiError} 503 `ENGINE_UNAVAILABLE` se l'engine non risponde.
 */
export async function validateDeck(
  body: DeckSaveBody,
  signal?: AbortSignal,
): Promise<DeckValidationDto> {
  if (shouldUseMocks()) {
    const { valid, problems, elementBalance } = saveDeckMock(0, body)
    return mockResponse({ valid, problems, elementBalance }, signal)
  }
  return request<DeckValidationDto>('/decks/validate', { method: 'POST', body, signal })
}

/** Una carta proposta per una casella (`GET /api/decks/{id}/candidates`, §5.3). */
export interface CandidateDto {
  cardId: number
  owned: boolean
  /** Solo per i pianeti: ATK e DEF nel Cielo, voce per voce. */
  effectiveStats?: EffectiveStatsDto
  /** Solo per l'Ascendente: le carte del Cielo che ricevono il suo bonus. */
  boosts?: number[]
  /** Carte per elemento con questa carta nella casella (al posto di quella di adesso). */
  balanceAfter: Record<string, number>
  /** Regole che questa scelta farebbe violare in più rispetto al Cielo salvato (es. "V8"). */
  makesInvalid: string[]
}

/**
 * Le carte per una casella di un Cielo salvato, calcolate dall'engine sul Cielo salvato: valori
 * nel Cielo, equilibrio dopo la scelta e regole violate. Anche quelle che non possiedi
 * (`includeMissing`), da mostrare come non utilizzabili.
 *
 * @param deckId Cielo salvato.
 * @param slot Casella.
 * @param signal Per annullare la richiesta.
 * @returns Le carte, in ordine di numero editoriale.
 * @throws {import('@/lib/http').ApiError} 404 se il Cielo non è tuo, 503 se l'engine non risponde.
 */
export async function fetchCandidates(
  deckId: number,
  slot: DeckSlot,
  signal?: AbortSignal,
): Promise<CandidateDto[]> {
  if (shouldUseMocks()) return mockResponse([], signal)
  const params = new URLSearchParams({ slot, includeMissing: 'true' })
  const res = await request<{ slot: DeckSlot; items: CandidateDto[] }>(
    `/decks/${deckId}/candidates?${params}`,
    { signal },
  )
  return res.items
}
