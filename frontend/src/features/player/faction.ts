import { shouldUseMocks } from '@/config/env'
import type { Element, GodCode } from '@/domain/game'
import { request } from '@/lib/http'
import { factionsMock, myFactionMock } from '@/mocks/faction'
import { mockResponse } from '@/mocks/mockResponse'

/** Un Dio della fase 1 con il bonus che dà alle creature del suo elemento (§11.1). */
export interface FactionInfo {
  god: GodCode
  element: Element
  atkBonus: number
  defBonus: number
}

/**
 * La tua Fazione e la finestra di cambio (`GET /api/players/me/faction`, §11.2). Le date le
 * calcola il backend: il frontend non ricava le lune piene.
 */
export interface MyFaction {
  current: { god: GodCode; element: Element } | null
  /** Se è aperta è quella in corso, altrimenti la prossima: c'è sempre. */
  window: { open: boolean; opensAt: string; closesAt: string }
  /** Già cambiata in questo ciclo lunare (la prima scelta non conta). */
  changedThisCycle: boolean
  /** Per ogni tuo Cielo, quante creature hanno l'elemento di ciascun Dio (l'Ascendente no). */
  deckImpact: { deckId: number; name: string; creatures: Record<GodCode, number> }[]
}

/**
 * I quattro Dei con i loro bonus: `GET /api/factions`. I valori vengono dal backend; nomi e
 * testi restano nel frontend.
 *
 * @param signal Per annullare la richiesta.
 * @returns I Dei.
 */
export async function fetchFactions(signal?: AbortSignal): Promise<FactionInfo[]> {
  if (shouldUseMocks()) return mockResponse(factionsMock(), signal)
  return request<FactionInfo[]>('/factions', { signal })
}

/**
 * La tua Fazione, la finestra della luna piena e l'impatto sui tuoi Cieli.
 *
 * @param signal Per annullare la richiesta.
 * @returns Lo stato.
 */
export async function fetchMyFaction(signal?: AbortSignal): Promise<MyFaction> {
  if (shouldUseMocks()) return mockResponse(myFactionMock(), signal)
  return request<MyFaction>('/players/me/faction', { signal })
}
