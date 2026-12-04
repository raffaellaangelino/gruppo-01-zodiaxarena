import type { Catalog } from '@/features/cards/queries'
import { cardThumb } from '@/features/cards/thumb'
import type { Challenge } from '@/features/challenges/types'
import type { DeckDto } from '@/features/decks/dto'
import { skyWarnings } from '@/features/decks/sky'
import { toDeck } from '@/features/decks/dto'
import type { HomeSummary, WaitingItem } from '@/features/home/types'
import type { MissionsBoard } from '@/features/missions/api'
import type { ShopCatalog } from '@/features/shop/types'
import type { Trade } from '@/features/trades/types'

/**
 * La Home composta dalle API che il backend ha già, finché manca `GET /api/home` (contratto §3.2):
 *
 * - "Ti aspettano": le sfide ricevute in attesa e le partite giocate da guardare (`/challenges/me`,
 *   come la pagina Sfide · Da giocare). Gli scambi arrivano con il loro endpoint.
 * - Il tuo Cielo: il primo mazzo (`/decks/{id}`), valido se lo è per il backend e per gli avvisi
 *   in anteprima del Cielo (le regole V1–V8 del backend sono ancora spente), come nella sua pagina.
 * - "Ti aspettano" comprende anche gli scambi ricevuti in attesa (`GET /api/trades?box=RECEIVED`).
 * - Pacchetti: dal Negozio (`GET /api/shop/packs`), quanti se ne possono aprire con il saldo (il
 *   più economico) e il contatore del Sole; se il Negozio non risponde, `null` ("In arrivo").
 * - Sfide premiate e missioni del giorno: dalle Missioni (`GET /api/missions`); se non rispondono,
 *   `null` ("In arrivo").
 * - La luna piena non ha ancora una fonte: `null`, e la Home non la mostra.
 *
 * @param toPlay Sfide da giocare (ricevute in attesa e giocate non ancora viste).
 * @param deck Il primo mazzo del giocatore, oppure `null`.
 * @param catalog Catalogo delle carte.
 * @param tradesReceived Scambi ricevuti.
 * @param shop Il Negozio, oppure `null` se non ha risposto.
 * @param missions Le missioni, oppure `null` se non hanno risposto.
 * @returns I dati della Home.
 */
export function composeHome(
  toPlay: Challenge[],
  deck: DeckDto | null,
  catalog: Catalog,
  tradesReceived: Trade[] = [],
  shop: ShopCatalog | null = null,
  missions: MissionsBoard | null = null,
): HomeSummary {
  const cheapest = shop && shop.packs.length > 0 ? Math.min(...shop.packs.map((p) => p.price)) : 0
  const waiting: WaitingItem[] = [
    ...toPlay
      .filter((c) => c.status === 'PENDING')
      .map((c): WaitingItem => ({
        kind: 'CHALLENGE_RECEIVED',
        id: c.id,
        from: c.opponent,
        receivedAt: c.createdAt,
      })),
    ...toPlay
      .filter((c) => c.status === 'PLAYED' && c.matchId !== null)
      .map((c): WaitingItem => ({
        kind: 'REPLAY_UNSEEN',
        id: c.matchId as number,
        opponent: c.opponent,
      })),
    ...tradesReceived
      .filter((t) => t.status === 'PENDING')
      .map((t): WaitingItem => ({
        kind: 'TRADE_RECEIVED',
        id: t.id,
        from: t.counterpart,
        // Dal punto di vista di chi riceve: "ricevi" sono le carte offerte
        cardsOffered: t.receive.reduce((n, c) => n + c.quantity, 0),
        cardsRequested: t.give.reduce((n, c) => n + c.quantity, 0),
        expiresAt: t.expiresAt,
      })),
  ]
  return {
    rewardedChallenges: missions?.rewardedChallenges ?? null,
    waiting,
    deck: deck && {
      name: deck.name,
      valid: deck.valid && skyWarnings(deck.slots, catalog).length === 0,
      cards: toDeck(deck, catalog).cards.map(cardThumb),
    },
    missions: missions && {
      done: missions.daily.items.filter((m) => m.completed).length,
      total: missions.daily.items.length,
    },
    packs:
      shop && cheapest > 0
        ? { affordable: Math.floor(shop.balance / cheapest), sunCounter: shop.sunCounter }
        : null,
    fullMoon: null,
  }
}
