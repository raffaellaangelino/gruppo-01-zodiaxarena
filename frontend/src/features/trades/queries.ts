import { queryOptions, useSuspenseQuery, type QueryClient } from '@tanstack/react-query'
import { fetchTheirTradableCards, fetchTrades } from '@/features/trades/api'
import type { Trade, TradeBox } from '@/features/trades/types'
import { collectionQuery } from '@/features/collection/queries'
import { HOME_KEY } from '@/features/home/keys'
import { playerSummaryQuery } from '@/features/player/queries'
import { pollInterval } from '@/features/live/liveStatus'

/** Chiave comune degli scambi: basta invalidarla per riscaricare tutte le liste. */
export const TRADES_KEY = ['trades'] as const

/**
 * Riscarica ciò che dipende dagli scambi: le liste, la collezione (copie scambiabili, carte
 * ricevute o cedute), la Home (la prossima mossa) e il riepilogo del giocatore (il numero sulla
 * voce Scambi). Da chiamare dopo ogni azione su uno scambio e a ogni evento `TRADE_*`.
 *
 * @param queryClient Cache delle richieste.
 */
export async function refreshTrades(queryClient: QueryClient): Promise<void> {
  await Promise.all([
    queryClient.invalidateQueries({ queryKey: TRADES_KEY }),
    queryClient.invalidateQueries({ queryKey: collectionQuery.queryKey }),
    queryClient.invalidateQueries({ queryKey: HOME_KEY }),
    // Il numero sulla voce Scambi della barra (`pending.trades` di /players/me)
    queryClient.invalidateQueries({ queryKey: playerSummaryQuery.queryKey }),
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
    // Con gli eventi in tempo reale basta un controllo di sicurezza (`liveStatus`)
    refetchInterval: pollInterval,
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
