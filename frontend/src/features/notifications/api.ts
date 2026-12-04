import { shouldUseMocks } from '@/config/env'
import { request } from '@/lib/http'
import { mockResponse } from '@/mocks/mockResponse'

/** Tipi di notifica del backend (contratto API §13.1). */
export type NotificationType =
  | 'CHALLENGE_RECEIVED'
  | 'MATCH_READY'
  | 'CHALLENGE_DECLINED'
  | 'CHALLENGE_EXPIRED'
  | 'CHALLENGE_CANCELLED'
  | 'TRADE_RECEIVED'
  | 'TRADE_ACCEPTED'
  | 'TRADE_DECLINED'
  | 'TRADE_WITHDRAWN'
  | 'TRADE_INVALID'
  | 'FRIEND_REQUEST_RECEIVED'
  | 'FRIEND_REQUEST_ACCEPTED'
  | 'MISSION_COMPLETED'
  | 'FACTION_WINDOW_OPEN'
  | 'SUN_GUARANTEED_NEXT'

/** Una notifica come la manda il backend (`GET /api/notifications`). */
export interface NotificationDto {
  id: number
  /** Stringa e non solo {@link NotificationType}: un tipo nuovo del backend non deve rompere nulla. */
  type: NotificationType | (string & {})
  createdAt: string
  read: boolean
  /** Chi l'ha causata; `null` per quelle del sistema (missioni, luna piena). */
  actor: { id: number; nickname: string } | null
  /** Gli id a cui si riferisce: ci sono solo quelli che servono. */
  ref: { challengeId?: number; matchId?: number; tradeId?: number; friendshipId?: number }
}

/** Risposta di `GET /api/notifications`. */
interface NotificationListDto {
  items: NotificationDto[]
  nextCursor: string | null
}

/**
 * Quante notifiche chiedere: il massimo del backend. Il pannello mostra solo gli ultimi 7 giorni,
 * quindi una pagina basta.
 */
const PAGE_SIZE = 50

/**
 * Le notifiche del giocatore, dalla più recente: `GET /api/notifications`.
 *
 * @param signal Per annullare.
 * @returns Le notifiche.
 */
export async function fetchNotifications(signal?: AbortSignal): Promise<NotificationDto[]> {
  if (shouldUseMocks()) return mockResponse([], signal)
  const page = await request<NotificationListDto>(`/notifications?limit=${PAGE_SIZE}`, { signal })
  return page.items
}

/**
 * Segna come lette alcune notifiche, o tutte: `POST /api/notifications/read`. Vale su tutti i
 * dispositivi del giocatore.
 *
 * @param target Gli id, oppure `'all'`.
 */
export async function markNotificationsRead(target: number[] | 'all'): Promise<void> {
  if (shouldUseMocks()) return
  await request<void>('/notifications/read', {
    method: 'POST',
    body: target === 'all' ? { all: true } : { ids: target },
  })
}
