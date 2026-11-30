import { queryOptions, useSuspenseQuery, type QueryClient } from '@tanstack/react-query'
import { fetchTheirTradableCards, fetchTrades } from '@/features/trades/api'
import type { Trade, TradeBox } from '@/features/trades/types'
import { collectionQuery } from '@/features/collection/queries'

/** Ogni quanto si riguardano le liste mentre la pagina è aperta, come per le sfide. */
const REFRESH_MS = 30_000

/** Chiave comune degli scambi: basta invalidarla per riscaricare tutte le liste. */
export const TRADES_KEY = ['trades'] as const

/**
 * Riscarica ciò che dipende dagli scambi: le liste e la collezione (copie scambiabili, carte
 * ricevute o cedute). Da chiamare dopo ogni azione su uno scambio.
 *
 * @param queryClient Cache delle richieste.
 */
export async function refreshTrades(queryClient: QueryClient): Promise<void> {
  await Promise.all([
    queryClient.invalidateQueries({ queryKey: TRADES_KEY }),
    queryClient.invalidateQueries({ queryKey: collectionQuery.queryKey }),
  ])
}

/**
 * Richiesta di una lista di scambi.
 *
 * @param box Quale lista.
 * @returns Le opzioni della richiesta.
 */
export const tradesQuery = (box: TradeBox) =>
  queryOptions({
    queryKey: [...TRADES_KEY, box],
    queryFn: ({ signal }) => fetchTrades(box, signal),
    refetchInterval: REFRESH_MS,
  })

/**
 * Una lista di scambi, già pronta (la pagina aspetta con la Suspense del guscio).
 *
 * @param box Quale lista.
 * @returns Gli scambi.
 */
export function useTrades(box: TradeBox): Trade[] {
  return useSuspenseQuery(tradesQuery(box)).data
}

/**
 * Richiesta delle carte scambiabili di un altro giocatore.
 *
 * @param playerId Giocatore.
 * @returns Le opzioni della richiesta.
 */
export const theirTradableCardsQuery = (playerId: number) =>
  queryOptions({
    queryKey: [...TRADES_KEY, 'tradable', playerId],
    queryFn: ({ signal }) => fetchTheirTradableCards(playerId, signal),
  })
