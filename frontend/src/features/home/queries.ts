import { queryOptions, useSuspenseQuery, type QueryClient } from '@tanstack/react-query'
import { catalogQuery, useCatalog } from '@/features/cards/queries'
import type { DeckDto } from '@/features/decks/dto'
import { fetchDeck } from '@/features/decks/api'
import { DECKS_KEY } from '@/features/decks/queries'
import { activeDeck } from '@/features/home/activeDeck'
import { fetchHome } from '@/features/home/api'
import { HOME_KEY } from '@/features/home/keys'
import type { HomeData, HomeSummary } from '@/features/home/types'
import { pollInterval } from '@/features/live/liveStatus'
import { playerSummaryQuery, usePlayerSummary } from '@/features/player/queries'

/** Il mazzo della Home: il primo del giocatore, oppure nessuno. */
const homeDeckQuery = (deckId: number | null) =>
  deckId === null
    ? queryOptions<DeckDto | null>({ queryKey: ['decks', 'none'], queryFn: () => null })
    : queryOptions<DeckDto | null>({
        // Stessa chiave di `deckQuery`: un salvataggio nel Cielo aggiorna anche la Home.
        queryKey: [...DECKS_KEY, 'raw', deckId],
        queryFn: ({ signal }) => fetchDeck(deckId, signal),
      })

/** Mette in cache catalogo e Cielo, così all'ingresso la Home è subito pronta. */
async function warmDeck(client: QueryClient): Promise<void> {
  const player = await client.ensureQueryData(playerSummaryQuery)
  await Promise.all([
    client.ensureQueryData(catalogQuery),
    client.ensureQueryData(homeDeckQuery(player.deckIds[0] ?? null)),
  ])
}

/**
 * Richiesta della Home (`GET /api/home`): la carica `BootGate` all'ingresso, insieme a catalogo
 * e Cielo. La rinfrescano le azioni e gli eventi che la cambiano (`HOME_KEY`) e, senza eventi in
 * diretta, il solito intervallo.
 */
export const homeSummaryQuery = queryOptions({
  queryKey: [...HOME_KEY, 'summary'],
  queryFn: async ({ signal, client }): Promise<HomeData> => {
    const [home] = await Promise.all([fetchHome(signal), warmDeck(client)])
    return home
  },
  refetchInterval: pollInterval,
})

/**
 * Dati della Home, già pronti (li carica `BootGate` insieme al riepilogo del giocatore). Il
 * Cielo è quello con cui giochi le sfide, il primo dei tuoi mazzi: si aggiorna appena lo salvi.
 *
 * @returns I dati della Home.
 */
export function useHomeSummary(): HomeSummary {
  const home = useSuspenseQuery(homeSummaryQuery).data
  const catalog = useCatalog()
  const deckId = usePlayerSummary().deckIds[0] ?? null
  const deck = useSuspenseQuery(homeDeckQuery(deckId)).data
  return { ...home, deck: activeDeck(deck, catalog) }
}
