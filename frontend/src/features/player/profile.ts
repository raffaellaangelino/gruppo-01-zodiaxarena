import { shouldUseMocks } from '@/config/env'
import type { Faction, Progress, SignCode } from '@/domain/game'
import { request } from '@/lib/http'
import { mockResponse } from '@/mocks/mockResponse'
import { myProfileMock, publicProfileMock } from '@/mocks/profile'

/** Partite giocate (anche quelle non ancora viste) e come sono andate. */
export interface PlayerStats {
  played: number
  wins: number
  losses: number
  draws: number
}

/** Il tuo profilo: `GET /api/players/me/profile` (contratto API §10.3). */
export interface MyProfile {
  nickname: string
  sign: SignCode
  faction: Faction | null
  /** `null` per gli account creati prima che il backend salvasse la data. */
  joinedAt: string | null
  stats: PlayerStats
  /** Le carte in vetrina (id del catalogo), nell'ordine scelto; solo quelle ancora possedute. */
  showcase: number[]
  collection: { creatures: Progress; ascendants: Progress }
}

/** Il profilo di un altro giocatore: `GET /api/players/{nickname}` (§10.4). */
export interface PublicProfile {
  id: number
  nickname: string
  sign: SignCode
  /** Solo se avete già giocato insieme (`faced`), come per il PlayerRef. */
  faction: Faction | null
  faced: boolean
  joinedAt: string | null
  stats: PlayerStats
  showcase: number[]
  /** Dal tuo punto di vista; `null` sul tuo profilo. */
  headToHead: { wins: number; losses: number; draws: number } | null
  /** Sfida già in attesa tra voi (in un verso o nell'altro). */
  pendingChallengeId: number | null
  isMe: boolean
}

/** Carte massime in vetrina. */
export const SHOWCASE_MAX = 6

/**
 * Il tuo profilo, con statistiche, vetrina e Collezione.
 *
 * @param signal Per annullare la richiesta.
 * @returns Il profilo.
 */
export async function fetchMyProfile(signal?: AbortSignal): Promise<MyProfile> {
  if (shouldUseMocks()) return mockResponse(myProfileMock(), signal)
  return request<MyProfile>('/players/me/profile', { signal })
}

/**
 * Il profilo pubblico di un giocatore, per nickname (senza distinguere le maiuscole).
 *
 * @param nickname Nickname.
 * @param signal Per annullare la richiesta.
 * @returns Il profilo.
 * @throws {import('@/lib/http').ApiError} 404 se non esiste.
 */
export async function fetchPublicProfile(
  nickname: string,
  signal?: AbortSignal,
): Promise<PublicProfile> {
  if (shouldUseMocks()) return mockResponse(publicProfileMock(nickname), signal)
  return request<PublicProfile>(`/players/${encodeURIComponent(nickname)}`, { signal })
}

/**
 * Salva la vetrina: `PUT /api/players/me/showcase` (sostituisce tutta la vetrina, `[]` la svuota).
 *
 * @param cardIds Fino a {@link SHOWCASE_MAX} carte possedute, nell'ordine voluto.
 * @returns Le carte salvate.
 * @throws {import('@/lib/http').ApiError} 422 `CARD_NOT_OWNED` se una carta non è più tua.
 */
export async function saveShowcase(cardIds: number[]): Promise<number[]> {
  if (shouldUseMocks()) return cardIds
  const saved = await request<{ cardIds: number[] }>('/players/me/showcase', {
    method: 'PUT',
    body: { cardIds },
  })
  return saved.cardIds
}
