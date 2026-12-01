import { RECYCLE_VALUE } from '@/domain/rules'
import type { CollectionEntry, OwnedCard } from '@/features/collection/types'

/**
 * Copie riciclabili di una carta, con la regola del backend (contratto §4.4): mai l'ultima copia,
 * mai una copia in un Cielo. Le copie scambiabili sono già quelle fuori dai Cieli, quindi è il
 * minimo tra le copie in più e quelle libere. Il totale coincide con `duplicates.copies`.
 *
 * @param owned La carta posseduta.
 * @returns Quante copie si possono riciclare adesso.
 */
export function recyclableCopies(owned: OwnedCard): number {
  return Math.max(0, Math.min(owned.quantity - 1, owned.tradableCopies))
}

/** Una carta che si può riciclare, con quante copie e quanto vale ognuna. */
export interface RecyclableEntry {
  entry: CollectionEntry
  owned: OwnedCard
  recyclable: number
  value: number
}

/**
 * Le carte con doppioni da riciclare, dalla più preziosa (le scelte che contano di più in cima).
 *
 * @param entries L'album.
 * @returns Le carte riciclabili.
 */
export function recyclableEntries(entries: CollectionEntry[]): RecyclableEntry[] {
  const list: RecyclableEntry[] = []
  for (const entry of entries) {
    if (!entry.owned) continue
    const recyclable = recyclableCopies(entry.owned)
    if (recyclable > 0)
      list.push({ entry, owned: entry.owned, recyclable, value: RECYCLE_VALUE[entry.card.tier] })
  }
  return list.sort((a, b) => b.value - a.value || a.entry.order - b.entry.order)
}
