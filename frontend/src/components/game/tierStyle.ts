import type { Tier } from '@/domain/game'

/**
 * Colori della rarità, dai token dei tier: un solo posto per tutte le schermate che
 * mostrano una carta (Collezione, Cielo, Riciclo, Backoffice). Le classi restano scritte
 * per intero perché Tailwind le trovi nel sorgente.
 */

/** Testo nel colore della rarità (versione leggibile su fondo scuro). */
export const TIER_TEXT: Record<Tier, string> = {
  COMMON: 'text-tier-comune-text',
  RARE: 'text-tier-rara-text',
  EPIC: 'text-tier-epica-text',
  LEGENDARY: 'text-tier-leggendaria-text',
  ASCENDANT: 'text-tier-ascendente-text',
}

/** Filo interno di 1 px nel colore della rarità (miniature del Cielo). */
export const TIER_RING: Record<Tier, string> = {
  COMMON: 'inset-ring-tier-comune-text/70',
  RARE: 'inset-ring-tier-rara-text/70',
  EPIC: 'inset-ring-tier-epica-text/70',
  LEGENDARY: 'inset-ring-tier-leggendaria-text/70',
  ASCENDANT: 'inset-ring-tier-ascendente-text/70',
}

/** Colore pieno della rarità come variabile CSS (rombi dei filtri, stili in linea). */
export const TIER_COLOR: Record<Tier, string> = {
  COMMON: 'var(--za-tier-comune)',
  RARE: 'var(--za-tier-rara)',
  EPIC: 'var(--za-tier-epica)',
  LEGENDARY: 'var(--za-tier-leggendaria)',
  ASCENDANT: 'var(--za-tier-ascendente)',
}
