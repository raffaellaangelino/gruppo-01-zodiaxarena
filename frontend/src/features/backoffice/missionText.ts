import type { Element } from '@/domain/game'
import { ELEMENT_LABELS } from '@/domain/labels'
import type { MissionPeriod, MissionType } from '@/features/backoffice/api'
import { plural } from '@/lib/plural'

/** I periodi, come li chiama la pagina Missioni del gioco. */
export const PERIOD_LABELS: Record<MissionPeriod, string> = {
  DAILY: 'Del giorno',
  WEEKLY: 'Della settimana',
  SPECIAL_WEEKLY: 'Sfida speciale',
  MONTHLY: 'Evento del mese',
}

/** I tipi: che cosa fa avanzare la missione (regole del backend, `MissionRules`). */
export const TYPE_LABELS: Record<MissionType, string> = {
  PLAY_CHALLENGES: 'Giocare sfide',
  WIN_CHALLENGES: 'Vincere sfide',
  WIN_AS_CHALLENGED: 'Vincere sfide ricevute',
  DISTINCT_OPPONENTS: 'Sfidare avversari diversi',
  WIN_BY_KO: 'Vincere per KO',
  WIN_WITHIN_ROUNDS: 'Vincere entro un numero di round',
  WIN_WITH_MARGIN: 'Vincere con PV rimasti',
  DEFEAT_CREATURES: 'Sconfiggere creature',
  DEAL_PV_DAMAGE: 'Infliggere danni ai PV',
  WIN_WITH_ELEMENT: 'Vincere con un elemento nel Cielo',
  WIN_WITH_SEASON_ELEMENT: 'Vincere con l’elemento della stagione',
  WATCH_REPLAYS: 'Guardare Rotoli',
}

/** Il tipo che chiede un parametro, e quale. */
export const TYPE_PARAMETER: Partial<Record<MissionType, 'maxRounds' | 'minPv' | 'element'>> = {
  WIN_WITHIN_ROUNDS: 'maxRounds',
  WIN_WITH_MARGIN: 'minPv',
  WIN_WITH_ELEMENT: 'element',
}

/** "di Fuoco", "d'Acqua": per i titoli. */
const ELEMENT_OF: Record<Element, string> = {
  FIRE: 'di Fuoco',
  EARTH: 'di Terra',
  AIR: 'd’Aria',
  WATER: 'd’Acqua',
}

/** I parametri di una missione, quelli che contano per il suo tipo. */
export interface MissionParams {
  target: number
  maxRounds: number | null
  minPv: number | null
  element: Element | null
}

/**
 * Il titolo proposto per una missione nuova, con le parole delle missioni che ci sono già
 * («Vinci 2 sfide in al massimo 10 round»). L'admin lo può cambiare.
 *
 * @param type Tipo.
 * @param p Obiettivo e parametri.
 * @returns Il titolo, o `''` se mancano i numeri.
 */
export function suggestedTitle(type: MissionType, p: MissionParams): string {
  const n = p.target
  if (!n || n < 1) return ''
  const sfide = plural(n, 'sfida', 'sfide')
  switch (type) {
    case 'PLAY_CHALLENGES':
      return `Gioca ${sfide}`
    case 'WIN_CHALLENGES':
      return `Vinci ${sfide}`
    case 'WIN_AS_CHALLENGED':
      return `Vinci ${plural(n, 'sfida ricevuta', 'sfide ricevute')}`
    case 'DISTINCT_OPPONENTS':
      return `Sfida ${plural(n, 'avversario', 'avversari diversi')}`
    case 'WIN_BY_KO':
      return `Vinci ${sfide} per KO`
    case 'WIN_WITHIN_ROUNDS':
      return p.maxRounds ? `Vinci ${sfide} in al massimo ${p.maxRounds} round` : ''
    case 'WIN_WITH_MARGIN':
      return p.minPv ? `Vinci ${sfide} con almeno ${p.minPv} PV rimasti` : ''
    case 'DEFEAT_CREATURES':
      return `Sconfiggi ${plural(n, 'creatura', 'creature')}`
    case 'DEAL_PV_DAMAGE':
      return `Infliggi ${plural(n, 'danno', 'danni')} ai PV`
    case 'WIN_WITH_ELEMENT':
      return p.element ? `Vinci ${sfide} con una carta ${ELEMENT_OF[p.element]} nel Cielo` : ''
    case 'WIN_WITH_SEASON_ELEMENT':
      return `Vinci ${sfide} con una carta dell'elemento della stagione`
    case 'WATCH_REPLAYS':
      return `Guarda ${plural(n, 'Rotolo', 'Rotoli')}`
  }
}

/**
 * Il codice proposto: periodo, tipo e obiettivo (`W_WIN_10`), come quelli che ci sono.
 *
 * @returns Il codice in maiuscolo.
 */
export function suggestedCode(period: MissionPeriod, type: MissionType, target: number): string {
  const prefix = { DAILY: 'D', WEEKLY: 'W', SPECIAL_WEEKLY: 'S', MONTHLY: 'M' }[period]
  return `${prefix}_${type}${target > 0 ? `_${target}` : ''}`
}

/** `AAAA-MM-GG` → `GG/MM/AAAA`. */
const showDate = (iso: string) => iso.split('-').reverse().join('/')

/**
 * Il periodo di validità in parole: «sempre», «dal 01/12/2026», «fino al 31/12/2026», «dal … al …».
 *
 * @param from Inizio (`AAAA-MM-GG`) o `null`.
 * @param to Fine o `null`.
 */
export function missionRange(from: string | null, to: string | null): string {
  if (from && to) return `dal ${showDate(from)} al ${showDate(to)}`
  if (from) return `dal ${showDate(from)}`
  if (to) return `fino al ${showDate(to)}`
  return 'sempre'
}

/** Il parametro del tipo in parole ("10 round", "almeno 8 PV", "Acqua"), o `null`. */
export function missionParameterText(m: {
  maxRounds: number | null
  minPv: number | null
  element: Element | null
}): string | null {
  if (m.maxRounds !== null) return `${m.maxRounds} round`
  if (m.minPv !== null) return `almeno ${m.minPv} PV`
  if (m.element !== null) return ELEMENT_LABELS[m.element]
  return null
}
