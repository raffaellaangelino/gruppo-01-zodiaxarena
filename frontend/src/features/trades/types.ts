import type { PlayerRef } from '@/domain/game'

/**
 * Stati di uno scambio (contratto API §9). `EXPIRED` esiste nel backend ma oggi non accade mai:
 * la scadenza non è ancora decisa (Q-12), quindi `expiresAt` resta `null`.
 */
export type TradeStatus = 'PENDING' | 'COMPLETED' | 'DECLINED' | 'WITHDRAWN' | 'EXPIRED' | 'INVALID'

/** Liste degli scambi: ricevuti in attesa, inviati (in attesa e non più validi), chiusi. */
export type TradeBox = 'RECEIVED' | 'SENT' | 'CLOSED'

/** Perché uno scambio non è più valido. */
export type TradeInvalidReason = 'CARD_NO_LONGER_AVAILABLE'

/** Una carta di uno scambio, con le copie. */
export interface TradeCard {
  cardId: number
  quantity: number
}

/**
 * Uno scambio, sempre dal punto di vista di chi guarda: `give` è ciò che dai, `receive` ciò che
 * ricevi (DAI a sinistra, RICEVI a destra in tutte le tavole).
 */
export interface Trade {
  id: number
  status: TradeStatus
  direction: 'RECEIVED' | 'SENT'
  counterpart: PlayerRef
  give: TradeCard[]
  receive: TradeCard[]
  /** Data e ora senza fuso, come le manda il backend (si leggono con `parseApiDate`). */
  createdAt: string
  expiresAt: string | null
  invalidReason: TradeInvalidReason | null
}

/** Le conseguenze per chi guarda (§9.4): cosa è nuovo per te, cosa cedi per l'ultima volta. */
export interface TradeConsequences {
  /** Carte che ricevi e non hai ("Ti manca"). */
  newForMe: ReadonlySet<number>
  /** Carte che dai e di cui è la tua ultima copia. */
  lastCopy: ReadonlySet<number>
}

/** Uno scambio con le conseguenze (`GET /api/trades/{id}`). */
export interface TradeDetail extends Trade {
  consequences: TradeConsequences
}

/** Una carta scambiabile di un altro giocatore (§9.2). */
export interface TheirTradableCard {
  cardId: number
  tradableCopies: number
  /** Non ce l'hai: segno "Ti manca". */
  missingForMe: boolean
}

/** Bozza di proposta: con chi e quali carte, per precompilare il tavolo (Riproponi, Controproponi). */
export interface TradeDraft {
  counterpart: PlayerRef
  give: TradeCard[]
  receive: TradeCard[]
}
