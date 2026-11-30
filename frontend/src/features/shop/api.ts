import { shouldUseMocks } from '@/config/env'
import type { Catalog } from '@/features/cards/queries'
import type { PackOpening, ShopCatalog } from '@/features/shop/types'
import { ApiError, request } from '@/lib/http'
import { mockResponse } from '@/mocks/mockResponse'
import { openingMock, purchaseMock, shopCatalogMock } from '@/mocks/shop'

/** Quello che serve ai dati di esempio: saldo vero, catalogo e collezione. */
export interface ShopSampleContext {
  credits: number
  catalog: Catalog
  owned: ReadonlySet<number>
}

/**
 * Il Negozio: `GET /api/shop/packs` (contratto §6.1). Pacchetti, prezzi, struttura e probabilità
 * vengono dal backend: niente è scritto nel frontend.
 *
 * @param signal Per annullare la richiesta.
 * @param sample Contesto dei dati di esempio.
 * @returns Saldo, contatore del Sole e pacchetti.
 */
export async function fetchShop(
  signal: AbortSignal,
  sample: ShopSampleContext,
): Promise<ShopCatalog> {
  if (shouldUseMocks()) return mockResponse(shopCatalogMock(sample.credits), signal)
  return request<ShopCatalog>('/shop/packs', { signal })
}

/**
 * Compra e apre un pacchetto: `POST /api/shop/packs/{code}/purchase` (contratto §6.2). La chiave di
 * idempotenza fa sì che un doppio clic o un nuovo tentativo non comprino due volte.
 *
 * @param code Pacchetto.
 * @param idempotencyKey Chiave dell'acquisto (una per tentativo dell'utente).
 * @param sample Contesto dei dati di esempio.
 * @returns L'apertura.
 * @throws {ApiError} 409 `INSUFFICIENT_CREDITS` o `LIMIT_REACHED`, 0 se il server non risponde.
 */
export async function purchasePack(
  code: string,
  idempotencyKey: string,
  sample: ShopSampleContext,
): Promise<PackOpening> {
  if (shouldUseMocks())
    return mockResponse(purchaseMock(code, sample.credits, sample.catalog, sample.owned))
  return request<PackOpening>(`/shop/packs/${encodeURIComponent(code)}/purchase`, {
    method: 'POST',
    headers: { 'Idempotency-Key': idempotencyKey },
  })
}

/**
 * Un'apertura già fatta, per ritrovare il riepilogo: `GET /api/shop/openings/{id}`.
 *
 * @param id Apertura.
 * @param signal Per annullare la richiesta.
 * @returns L'apertura, oppure `null` se non esiste o non è del giocatore.
 */
export async function fetchOpening(id: number, signal: AbortSignal): Promise<PackOpening | null> {
  if (shouldUseMocks()) return mockResponse(openingMock(id), signal)
  try {
    return await request<PackOpening>(`/shop/openings/${id}`, { signal })
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) return null
    throw error
  }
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
