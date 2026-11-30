import type { PlayerRef, Tier } from '@/domain/game'
import type { CardDefinition } from '@/features/cards/types'
import type { Catalog } from '@/features/cards/queries'
import type { Collection, OwnedCard } from '@/features/collection/types'
import type { Challenge } from '@/features/challenges/types'
import type { Trade, TradeCard } from '@/features/trades/types'
import { parseApiDate } from '@/lib/dates'

/** Rarità al singolare e al plurale, come nei riepiloghi del tavolo ("1 Epica · 2 Comuni"). */
const TIER_COUNT: Record<Tier, [string, string]> = {
  COMMON: ['Comune', 'Comuni'],
  RARE: ['Rara', 'Rare'],
  EPIC: ['Epica', 'Epiche'],
  LEGENDARY: ['Leggendaria', 'Leggendarie'],
  ASCENDANT: ['Ascendente', 'Ascendenti'],
}

/** Ordine delle rarità nei riepiloghi: dalla più preziosa. */
const TIER_ORDER: Tier[] = ['ASCENDANT', 'LEGENDARY', 'EPIC', 'RARE', 'COMMON']

/**
 * Composizione per rarità di un lato dello scambio: un'informazione, non una valutazione.
 *
 * @param cards Le carte del lato, con le copie.
 * @param catalog Il catalogo.
 * @returns Le voci ("1 Epica", "2 Comuni"), dalla rarità più alta; vuoto se il lato è vuoto.
 */
export function tierSummary(cards: TradeCard[], catalog: Catalog): { tier: Tier; text: string }[] {
  const counts = new Map<Tier, number>()
  for (const { cardId, quantity } of cards) {
    const tier = catalog.byId.get(cardId)?.tier
    if (tier) counts.set(tier, (counts.get(tier) ?? 0) + quantity)
  }
  return TIER_ORDER.filter((tier) => counts.has(tier)).map((tier) => {
    const n = counts.get(tier) ?? 0
    return { tier, text: `${n} ${TIER_COUNT[tier][n === 1 ? 0 : 1]}` }
  })
}

/** Quante carte (copie comprese) ha un lato. */
export const sideCount = (cards: TradeCard[]) => cards.reduce((sum, c) => sum + c.quantity, 0)

/** Una mia carta sul tavolo: posseduta, con quante copie posso dare e perché no. */
export interface MyTableCard {
  card: CardDefinition
  owned: OwnedCard
}

/**
 * Le mie carte per il lato DAI: tutte quelle possedute, le scambiabili prima (i doppioni in
 * cima se richiesto), poi quelle che restano mie con il motivo (nel Cielo, primo cielo).
 *
 * @param collection La mia collezione.
 * @param catalog Il catalogo.
 * @param duplicatesFirst Doppioni prima.
 * @returns Le carte nell'ordine del tavolo.
 */
export function myTableCards(
  collection: Collection,
  catalog: Catalog,
  duplicatesFirst: boolean,
): MyTableCard[] {
  const cards: MyTableCard[] = []
  for (const owned of collection.owned.values()) {
    const card = catalog.byId.get(owned.cardId)
    if (card) cards.push({ card, owned })
  }
  const rank = ({ owned }: MyTableCard) =>
    owned.tradableCopies === 0 ? 2 : duplicatesFirst && owned.quantity > 1 ? 0 : 1
  return cards.sort((a, b) => rank(a) - rank(b) || a.card.id - b.card.id)
}

/**
 * Copie che posso scambiare in tutto (pannello "Scambia con", stato vuoto).
 *
 * @param collection La mia collezione.
 * @returns Il totale delle copie scambiabili.
 */
export function tradableCopiesCount(collection: Collection): number {
  let total = 0
  for (const owned of collection.owned.values()) total += owned.tradableCopies
  return total
}

/** Un giocatore con cui hai già avuto a che fare, per il pannello "Scambia con". */
export interface TradePartner {
  player: PlayerRef
  /** Proposta tua ancora in attesa con lui. */
  pendingTrade: Trade | null
  /** Cosa scrivere sotto il nome. */
  note: string
}

/**
 * Giocatori recenti: prima quelli degli scambi, poi gli avversari delle sfide. Si costruisce dai
 * dati che già abbiamo, finché non ci sono amici e gruppi nel backend (§10).
 *
 * @param trades Scambi ricevuti, inviati e chiusi.
 * @param challenges Sfide da giocare e inviate.
 * @param limit Quanti al massimo.
 * @returns I giocatori, senza doppioni, dal più recente.
 */
export function tradePartners(trades: Trade[], challenges: Challenge[], limit = 5): TradePartner[] {
  const byId = new Map<number, TradePartner>()
  const sortedTrades = [...trades].sort(
    (a, b) => parseApiDate(b.createdAt) - parseApiDate(a.createdAt),
  )
  for (const trade of sortedTrades) {
    const known = byId.get(trade.counterpart.id)
    const pending = trade.status === 'PENDING' && trade.direction === 'SENT' ? trade : null
    if (!known) {
      byId.set(trade.counterpart.id, {
        player: trade.counterpart,
        pendingTrade: pending,
        note: pending ? 'proposta inviata' : 'ultimo scambio',
      })
    } else if (pending && !known.pendingTrade) {
      known.pendingTrade = pending
      known.note = 'proposta inviata'
    }
  }
  const sortedChallenges = [...challenges].sort(
    (a, b) => parseApiDate(b.createdAt) - parseApiDate(a.createdAt),
  )
  for (const challenge of sortedChallenges) {
    if (!byId.has(challenge.opponent.id)) {
      byId.set(challenge.opponent.id, {
        player: challenge.opponent,
        pendingTrade: null,
        note: 'avversario recente',
      })
    }
  }
  return [...byId.values()].slice(0, limit)
}
