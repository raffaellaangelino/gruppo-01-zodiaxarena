import type { PlanetCode, SignCode } from '@/domain/game'
import { toPlanetCode, toSignCode } from '@/domain/rules'
import type { MissionProgress } from '@/features/missions/api'
import { shouldUseMocks } from '@/config/env'
import { request } from '@/lib/http'
import { mockResponse } from '@/mocks/mockResponse'

/** Una delle 8 carte del mazzo natale: vale qualsiasi Casa. */
export interface NatalCard {
  /** Pianeta; `null` per l'Ascendente. */
  planet: PlanetCode | null
  sign: SignCode
  /** La carta del catalogo che la rappresenta (Casa I); `null` se manca dal catalogo. */
  cardId: number | null
  /** Ne hai almeno una copia, di qualsiasi Casa. */
  owned: boolean
}

/** Il mazzo natale (o la sua anteprima, con `configured` falso). */
export interface NatalDeck {
  /** Il giocatore l'ha già scelto: le carte non cambiano più. */
  configured: boolean
  /** Crediti del completamento, una volta sola. */
  reward: number
  completed: boolean
  completedAt: string | null
  /** Carte possedute sulle 8; `null` se non è scelto e non è un'anteprima. */
  progress: MissionProgress | null
  /** Sole, Luna, Mercurio, Venere, Marte, Giove, Saturno, Ascendente; vuota se non è scelto. */
  cards: NatalCard[]
}

/** I dati di nascita: non si salvano, restano solo le carte. */
export interface NatalBirthData {
  /** `AAAA-MM-GG`: deve dare il segno solare dell'iscrizione. */
  birthDate: string
  /** `HH:mm`, ora italiana; `null` se non si conosce (il backend usa mezzogiorno). */
  birthTime: string | null
  /** Segno dell'Ascendente, dichiarato dal giocatore. */
  ascendant: SignCode
}

interface NatalCardDto {
  planet: string | null
  sign: string
  cardDefinitionId: number | null
  owned: boolean
}

interface NatalDeckDto {
  configured: boolean
  reward: number
  completed: boolean
  completedAt: string | null
  timeKnown: boolean | null
  progress: MissionProgress | null
  cards: NatalCardDto[]
}

const toNatalDeck = (dto: NatalDeckDto): NatalDeck => ({
  configured: dto.configured,
  reward: dto.reward,
  completed: dto.completed,
  completedAt: dto.completedAt,
  progress: dto.progress,
  cards: dto.cards.flatMap((card) => {
    const sign = toSignCode(card.sign)
    if (!sign) return []
    return [
      {
        planet: card.planet ? toPlanetCode(card.planet) : null,
        sign,
        cardId: card.cardDefinitionId,
        owned: card.owned,
      },
    ]
  }),
})

const body = (data: NatalBirthData) => ({
  birthDate: data.birthDate,
  ...(data.birthTime ? { birthTime: data.birthTime } : {}),
  ascendant: data.ascendant,
})

/**
 * Il mazzo natale del giocatore: `GET /api/missions/natal`. Il premio arriva da solo quando le 8
 * carte sono tutte nella collezione (evento `NATAL_DECK_COMPLETED`).
 *
 * @param signal Per annullare.
 * @returns Lo stato; `configured` falso finché il giocatore non lo sceglie.
 */
export async function fetchNatalDeck(signal?: AbortSignal): Promise<NatalDeck> {
  // Senza backend: ancora da scegliere (anteprima e scelta chiedono il backend vero)
  if (shouldUseMocks())
    return mockResponse(
      {
        configured: false,
        reward: 200,
        completed: false,
        completedAt: null,
        progress: null,
        cards: [],
      },
      signal,
    )
  return toNatalDeck(await request<NatalDeckDto>('/missions/natal', { signal }))
}

/**
 * Le 8 carte dai dati di nascita, senza salvare niente: `POST /api/missions/natal/preview`.
 *
 * @param data Data, ora (facoltativa) e Ascendente.
 * @returns L'anteprima (`configured` falso).
 * @throws {ApiError} 422 `BIRTH_DATE_MISMATCH` se la data non dà il Sole dell'iscrizione.
 */
export async function previewNatalDeck(data: NatalBirthData): Promise<NatalDeck> {
  return toNatalDeck(
    await request<NatalDeckDto>('/missions/natal/preview', { method: 'POST', body: body(data) }),
  )
}

/**
 * Sceglie il mazzo natale, una volta sola: `POST /api/missions/natal`. Data e ora non si
 * salvano; se le 8 carte sono già tutte nella collezione il premio arriva subito.
 *
 * @param data Gli stessi dati dell'anteprima.
 * @returns Il mazzo natale scelto.
 * @throws {ApiError} 409 `NATAL_CHART_ALREADY_SET`, 422 `BIRTH_DATE_MISMATCH`.
 */
export async function setupNatalDeck(data: NatalBirthData): Promise<NatalDeck> {
  return toNatalDeck(
    await request<NatalDeckDto>('/missions/natal', { method: 'POST', body: body(data) }),
  )
}
