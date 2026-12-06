import { PLANET_LABELS, SIGN_LABELS } from '@/domain/labels'
import type { NatalCard } from '@/features/missions/natal'

/**
 * Il nome di una carta del mazzo natale: "Marte in Toro", "Ascendente Toro".
 *
 * @param card La carta.
 * @returns Il nome.
 */
export function natalCardName(card: Pick<NatalCard, 'planet' | 'sign'>): string {
  return card.planet
    ? `${PLANET_LABELS[card.planet]} in ${SIGN_LABELS[card.sign]}`
    : `Ascendente ${SIGN_LABELS[card.sign]}`
}
