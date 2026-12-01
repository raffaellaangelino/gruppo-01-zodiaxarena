import type { PlayerReferenceDto } from '@/features/challenges/dto'
import type {
  Trade,
  TradeCard,
  TradeDetail,
  TradeInvalidReason,
  TradeStatus,
} from '@/features/trades/types'

/** Forme del backend per gli scambi (`TradeItemDto`, `TradeDetailDto`). Le pagine usano i tipi di `types.ts`. */

/** Uno scambio nelle liste (`GET /api/trades?box=…`). */
export interface TradeItemDto {
  id: number
  status: TradeStatus
  direction: 'RECEIVED' | 'SENT'
  counterpart: PlayerReferenceDto
  give: TradeCard[]
  receive: TradeCard[]
  createdAt: string
  expiresAt: string | null
  invalidReason: TradeInvalidReason | null
}

/** Risposta di `GET /api/trades?box=…`. */
export interface TradeListDto {
  items: TradeItemDto[]
}

/** Dettaglio con le conseguenze (`GET /api/trades/{id}`, `POST /api/trades`). */
export interface TradeDetailDto extends TradeItemDto {
  consequences: {
    receive: { cardId: number; newForMe: boolean }[]
    give: { cardId: number; lastCopy: boolean }[]
  }
}

/**
 * Traduce uno scambio del backend. Come per le sfide, la controparte ha solo id e nickname:
 * l'avatar mostra l'iniziale.
 *
 * @param dto Scambio come lo manda il backend.
 * @returns Lo scambio.
 */
export function toTrade(dto: TradeItemDto): Trade {
  return {
    id: dto.id,
    status: dto.status,
    direction: dto.direction,
    counterpart: {
      id: dto.counterpart.id,
      nickname: dto.counterpart.nickname,
      faction: null,
      faced: false,
    },
    give: dto.give,
    receive: dto.receive,
    createdAt: dto.createdAt,
    expiresAt: dto.expiresAt,
    invalidReason: dto.invalidReason,
  }
}

/**
 * Traduce il dettaglio, con le conseguenze in due insiemi di id.
 *
 * @param dto Dettaglio come lo manda il backend.
 * @returns Lo scambio con le conseguenze.
 */
export function toTradeDetail(dto: TradeDetailDto): TradeDetail {
  return {
    ...toTrade(dto),
    consequences: {
      newForMe: new Set(dto.consequences.receive.filter((c) => c.newForMe).map((c) => c.cardId)),
      lastCopy: new Set(dto.consequences.give.filter((c) => c.lastCopy).map((c) => c.cardId)),
    },
  }
}
