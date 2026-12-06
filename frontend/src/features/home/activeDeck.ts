import type { Catalog } from '@/features/cards/queries'
import { cardThumb } from '@/features/cards/thumb'
import type { DeckDto } from '@/features/decks/dto'
import { toDeck } from '@/features/decks/dto'
import type { ActiveDeck } from '@/features/home/types'

/**
 * Il Cielo della Home: quello con cui giochi le sfide, con tutte le carte (Ascendente compreso),
 * valido se lo è per il backend (le regole le applica l'engine).
 *
 * @param deck Il mazzo, oppure `null` se il giocatore non ne ha.
 * @param catalog Catalogo delle carte.
 * @returns Il Cielo per la Banda, oppure `null`.
 */
export function activeDeck(deck: DeckDto | null, catalog: Catalog): ActiveDeck | null {
  return (
    deck && {
      name: deck.name,
      valid: deck.valid,
      cards: toDeck(deck, catalog).cards.map(cardThumb),
    }
  )
}
