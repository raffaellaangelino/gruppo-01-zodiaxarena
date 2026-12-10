import { queryOptions, skipToken, useQuery } from '@tanstack/react-query'
import { catalogQuery } from '@/features/cards/queries'
import { deckQuery } from '@/features/decks/queries'
import { activeDeck } from '@/features/home/activeDeck'
import { fetchHome } from '@/features/home/api'
import { HOME_KEY } from '@/features/home/keys'
import { pollInterval } from '@/features/live/liveStatus'

/** Riepilogo della Home. La richiesta è indipendente da Cielo e catalogo. */
export const homeSummaryQuery = queryOptions({
  queryKey: [...HOME_KEY, 'summary'],
  queryFn: ({ signal }) => fetchHome(signal),
  refetchInterval: pollInterval,
})

/** Il riepilogo si completa in background mentre la scena della Home è già disponibile. */
export function useHomeSummary(deckId: number | null) {
  const home = useQuery(homeSummaryQuery)
  const deck = useQuery(
    deckId === null ? { queryKey: ['decks', 'none'], queryFn: skipToken } : deckQuery(deckId),
  )
  const needsCatalog = !!deck.data && Object.values(deck.data.slots).some((id) => id !== null)
  const catalog = useQuery({ ...catalogQuery, enabled: needsCatalog })
  const ready =
    !!home.data && (deckId === null || (!!deck.data && (!needsCatalog || !!catalog.data)))
  const failed =
    (!home.data && home.isError) ||
    (deckId !== null && !deck.data && deck.isError) ||
    (needsCatalog && !catalog.data && catalog.isError)

  return {
    summary:
      ready && home.data
        ? {
            ...home.data,
            deck: deck.data
              ? activeDeck(deck.data, catalog.data ?? { cards: [], byId: new Map() })
              : null,
          }
        : null,
    rewarded: home.data?.rewardedChallenges ?? null,
    failed,
    retry() {
      if (home.isError) void home.refetch()
      if (deck.isError) void deck.refetch()
      if (needsCatalog && catalog.isError) void catalog.refetch()
    },
  }
}
