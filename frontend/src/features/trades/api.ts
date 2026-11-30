import { shouldUseMocks } from '@/config/env'
import { request } from '@/lib/http'
import { mockResponse } from '@/mocks/mockResponse'
import {
  toTrade,
  toTradeDetail,
  type TradeDetailDto,
  type TradeListDto,
} from '@/features/trades/dto'
import type {
  TheirTradableCard,
  Trade,
  TradeBox,
  TradeCard,
  TradeDetail,
} from '@/features/trades/types'

/*
 * Scambi (contratto API §9). Con i dati di esempio le liste sono vuote e le azioni non fanno
 * nulla: gli scambi si provano solo con il backend vero.
 */

/**
 * I miei scambi: `GET /api/trades?box=RECEIVED|SENT|CLOSED` (§9.1).
 *
 * @param box Quale lista.
 * @param signal Per annullare la richiesta.
 * @returns Gli scambi, dal più recente.
 */
export async function fetchTrades(box: TradeBox, signal?: AbortSignal): Promise<Trade[]> {
  if (shouldUseMocks()) return mockResponse([], signal)
  const { items } = await request<TradeListDto>(`/trades?box=${box}`, { signal })
  return items.map(toTrade)
}

/**
 * Uno scambio con le conseguenze per chi guarda: `GET /api/trades/{id}` (§9.4).
 *
 * @param id Scambio.
 * @param signal Per annullare la richiesta.
 * @returns Lo scambio con "ti manca" e "ultima copia".
 */
export async function fetchTrade(id: number, signal?: AbortSignal): Promise<TradeDetail> {
  return toTradeDetail(await request<TradeDetailDto>(`/trades/${id}`, { signal }))
}

/**
 * Le carte che un altro giocatore può dare: `GET /api/players/{id}/tradable-cards` (§9.2).
 *
 * @param playerId Giocatore.
 * @param signal Per annullare la richiesta.
 * @returns Le sue carte scambiabili, con il segno "ti manca".
 */
export async function fetchTheirTradableCards(
  playerId: number,
  signal?: AbortSignal,
): Promise<TheirTradableCard[]> {
  if (shouldUseMocks()) return mockResponse([], signal)
  return request<TheirTradableCard[]>(`/players/${playerId}/tradable-cards`, { signal })
}

/**
 * Propone uno scambio: `POST /api/trades` (§9.3).
 *
 * @param recipientId A chi.
 * @param give Le carte che dai.
 * @param receive Le carte che chiedi.
 * @returns Lo scambio creato.
 * @throws {import('@/lib/http').ApiError} 422 `TRADE_SIZE`, `CARD_NOT_TRADABLE`,
 *   `NOT_ENOUGH_COPIES`; 403 `NOT_FRIENDS`; 0 se il server non risponde.
 */
export async function createTrade(
  recipientId: number,
  give: TradeCard[],
  receive: TradeCard[],
): Promise<TradeDetail> {
  return toTradeDetail(
    await request<TradeDetailDto>('/trades', {
      method: 'POST',
      body: { recipientId, give, receive },
    }),
  )
}

/**
 * Accetta uno scambio ricevuto: `POST /api/trades/{id}/accept` (§9.5). Il trasferimento è
 * atomico: o si muovono tutte le carte o nessuna.
 *
 * @param id Scambio.
 * @throws {import('@/lib/http').ApiError} 409 `TRADE_NO_LONGER_VALID` con il motivo.
 */
export async function acceptTrade(id: number): Promise<void> {
  await request<unknown>(`/trades/${id}/accept`, { method: 'POST' })
}

/**
 * Rifiuta uno scambio ricevuto: `POST /api/trades/{id}/decline` (§9.5).
 *
 * @param id Scambio.
 * @throws {import('@/lib/http').ApiError} 409 se non è più in attesa.
 */
export async function declineTrade(id: number): Promise<void> {
  await request<void>(`/trades/${id}/decline`, { method: 'POST' })
}

/**
 * Ritira uno scambio inviato: `POST /api/trades/{id}/withdraw` (§9.5).
 *
 * @param id Scambio.
 * @throws {import('@/lib/http').ApiError} 409 se non è più in attesa.
 */
export async function withdrawTrade(id: number): Promise<void> {
  await request<void>(`/trades/${id}/withdraw`, { method: 'POST' })
}
