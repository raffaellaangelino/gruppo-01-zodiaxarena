import type { Tier } from '@/domain/game'

/** Colore del rombo di ogni rarità nei filtri (token dei tier delle carte). */
export const TIER_COLOR: Record<Tier, string> = {
  COMMON: 'var(--za-tier-comune)',
  RARE: 'var(--za-tier-rara)',
  EPIC: 'var(--za-tier-epica)',
  LEGENDARY: 'var(--za-tier-leggendaria)',
  ASCENDANT: 'var(--za-tier-ascendente)',
}

/** Aggiunge o toglie un valore da un filtro a scelta multipla. */
export const toggle = <T>(list: T[], value: T): T[] =>
  list.includes(value) ? list.filter((x) => x !== value) : [...list, value]
