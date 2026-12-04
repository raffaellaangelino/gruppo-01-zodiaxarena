import type { Catalog } from '@/features/cards/queries'
import { cardThumb } from '@/features/cards/thumb'
import type { DeckDto } from '@/features/decks/dto'
import { toDeck } from '@/features/decks/dto'
import { skyWarnings } from '@/features/decks/sky'
import type { ActiveDeck } from '@/features/home/types'

/**
 * Il Cielo della Home: quello con cui giochi le sfide, con tutte le carte (Ascendente compreso),
 * valido se lo è per il backend e per gli avvisi in anteprima del Cielo, come nella sua pagina.
 *
 * @param deck Il mazzo, oppure `null` se il giocatore non ne ha.
 * @param catalog Catalogo delle carte.
 * @returns Il Cielo per la Banda, oppure `null`.
 */
export function activeDeck(deck: DeckDto | null, catalog: Catalog): ActiveDeck | null {
  return (
    deck && {
      name: deck.name,
      valid: deck.valid && skyWarnings(deck.slots, catalog).length === 0,
      cards: toDeck(deck, catalog).cards.map(cardThumb),
    }
  )
}
