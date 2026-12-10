import { shouldUseMocks } from '@/config/env'
import type { Progress } from '@/domain/game'
import type { PlayerReferenceDto } from '@/features/challenges/dto'
import type { HomeData, WaitingItem } from '@/features/home/types'
import { request } from '@/lib/http'
import { homeSummaryMock } from '@/mocks/home'
import { mockResponse } from '@/mocks/mockResponse'

/** Una voce di "Ti aspettano" come la manda il backend: i campi dipendono da `kind`. */
type WaitingItemDto =
  | { kind: 'CHALLENGE_RECEIVED'; id: number; from: PlayerReferenceDto; receivedAt: string }
  | { kind: 'REPLAY_UNSEEN'; id: number; opponent: PlayerReferenceDto }
  | {
      kind: 'TRADE_RECEIVED'
      id: number
      from: PlayerReferenceDto
      cardsOffered: number
      cardsRequested: number
      expiresAt?: string | null
    }

/**
 * Risposta di `GET /api/home` (`HomeResponseDto`). Il Cielo (`deck`) non si usa: vedi
 * {@link fetchHome}.
 */
interface HomeDto extends Omit<HomeData, 'waiting'> {
  waiting: WaitingItemDto[]
}

/**
 * Il backend non manda ancora la Fazione dell'altro giocatore né se l'hai già affrontato: finché
 * non arrivano ha l'iniziale, come nelle Sfide.
 */
const playerRef = (dto: PlayerReferenceDto) => ({
  id: dto.id,
  nickname: dto.nickname,
  faction: null,
  faced: false,
})

function toWaitingItem(dto: WaitingItemDto): WaitingItem {
  switch (dto.kind) {
    case 'CHALLENGE_RECEIVED':
      return { kind: dto.kind, id: dto.id, from: playerRef(dto.from), receivedAt: dto.receivedAt }
    case 'REPLAY_UNSEEN':
      return { kind: dto.kind, id: dto.id, opponent: playerRef(dto.opponent) }
    case 'TRADE_RECEIVED':
      return {
        kind: dto.kind,
        id: dto.id,
        from: playerRef(dto.from),
        cardsOffered: dto.cardsOffered,
        cardsRequested: dto.cardsRequested,
        expiresAt: dto.expiresAt ?? null,
      }
  }
}

/** Un avanzamento che il backend potrebbe non mandare. */
const progress = (p: Progress | null | undefined): Progress | null => p ?? null

/**
 * Dati della Home: `GET /api/home` (contratto API §3.2), una richiesta per sfide premiate,
 * "Ti aspettano", missioni del giorno, pacchetti e luna piena. Voci sconosciute di "Ti aspettano"
 * si saltano.
 *
 * Il Cielo non viene da qui: il backend sceglie il mazzo modificato per ultimo, mentre le sfide
 * si giocano con il primo dei tuoi mazzi (`deckIds` di `/players/me`). La Home mostra quello con
 * cui giochi, letto a parte (`features/home/queries`).
 *
 * @param signal Per annullare la richiesta.
 * @returns La Home senza il Cielo.
 */
export async function fetchHome(signal?: AbortSignal): Promise<HomeData> {
  if (shouldUseMocks()) return mockResponse(homeSummaryMock(), signal)
  const dto = await request<HomeDto>('/home?includeDeck=false', { signal })
  const kinds = new Set<string>(['CHALLENGE_RECEIVED', 'REPLAY_UNSEEN', 'TRADE_RECEIVED'])
  return {
    rewardedChallenges: progress(dto.rewardedChallenges),
    waiting: dto.waiting.filter((w) => kinds.has(w.kind)).map(toWaitingItem),
    missions: progress(dto.missions),
    packs: dto.packs ?? null,
    fullMoon: dto.fullMoon ?? null,
  }
}
