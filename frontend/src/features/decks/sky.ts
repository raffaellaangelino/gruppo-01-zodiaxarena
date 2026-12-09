import type { Element, PlanetCode } from '@/domain/game'
import { ELEMENT_LABELS, PLANET_LABELS } from '@/domain/labels'
import type { Catalog } from '@/features/cards/queries'
import type { CardDefinition } from '@/features/cards/types'
import { AIR_DICE } from '@/features/cards/stats'
import type { EffectiveStatsDto } from '@/features/decks/dto'
import { DECK_SLOTS, type DeckSlot } from '@/features/decks/types'

/**
 * Il Cielo mentre lo si compone (S07, tavole Collezione-Cielo e Collezione-Cielo-Problemi): le
 * caselle, il conteggio degli elementi e gli avvisi.
 *
 * La validità e i problemi li decide il backend (con l'engine, `POST /api/decks/validate` mentre
 * si compone): qui si traducono soltanto in avvisi con la loro azione. Il conteggio locale degli
 * elementi resta per l'anteprima del selettore finché non usa i candidati del backend.
 */

/** Le caselle di un Cielo: per ognuna la carta del catalogo, oppure `null`. */
export type SkySlots = Record<DeckSlot, number | null>

/** Ordine della tavola (due colonne): Sole e Marte, Luna e Giove, Saturno e Mercurio, Venere e Ascendente. */
export const SKY_LAYOUT: readonly DeckSlot[] = [
  'SOLE',
  'MARTE',
  'LUNA',
  'GIOVE',
  'SATURNO',
  'MERCURIO',
  'VENERE',
  'ASCENDANT',
]

/** Carte di elemento per Cielo (regolamento e engine: da 1 a 3 creature per elemento). */
export const ELEMENT_RANGE = { min: 1, max: 3 } as const

/** Elementi nell'ordine delle Fazioni. */
export const SKY_ELEMENTS: readonly Element[] = ['FIRE', 'WATER', 'EARTH', 'AIR']

/**
 * Le carte nelle caselle.
 *
 * @param slots Caselle.
 * @param catalog Catalogo.
 * @returns Per ogni casella la carta, oppure `null`.
 */
export function slotCards(
  slots: SkySlots,
  catalog: Catalog,
): Record<DeckSlot, CardDefinition | null> {
  return Object.fromEntries(
    DECK_SLOTS.map((slot) => [
      slot,
      slots[slot] === null ? null : (catalog.byId.get(slots[slot]) ?? null),
    ]),
  ) as Record<DeckSlot, CardDefinition | null>
}

/**
 * Quante creature per elemento (l'Ascendente non combatte e non conta).
 *
 * @param slots Caselle.
 * @param catalog Catalogo.
 * @returns Il conteggio per elemento.
 */
export function elementCounts(slots: SkySlots, catalog: Catalog): Record<Element, number> {
  const counts: Record<Element, number> = { FIRE: 0, WATER: 0, EARTH: 0, AIR: 0 }
  for (const slot of DECK_SLOTS) {
    if (slot === 'ASCENDANT') continue
    const card = slots[slot] === null ? undefined : catalog.byId.get(slots[slot])
    if (card) counts[card.element] += 1
  }
  return counts
}

/** Un avviso in anteprima, con quello che lo risolve. */
export type SkyWarning =
  | { kind: 'MISSING'; slots: DeckSlot[] }
  | { kind: 'ELEMENT_NONE'; element: Element }
  | { kind: 'ELEMENT_TOO_MANY'; element: Element; count: number }

/**
 * Le caselle sono uguali? (per "Modifiche non salvate").
 *
 * @param a Prime caselle.
 * @param b Seconde caselle.
 * @returns `true` se ogni casella ha la stessa carta.
 */
export function sameSlots(a: SkySlots, b: SkySlots): boolean {
  return DECK_SLOTS.every((slot) => a[slot] === b[slot])
}

/** Un problema del Cielo mandato dal backend (`DeckProblem`, regole V1–V8 dell'engine). */
export interface ServerProblem {
  rule: string
  code: string
  element?: string
  planet?: string
}

/** L'elemento di un problema del backend, in italiano (engine) o in inglese. */
const ELEMENT_CODES: Record<string, Element> = {
  FUOCO: 'FIRE',
  FIRE: 'FIRE',
  ACQUA: 'WATER',
  WATER: 'WATER',
  TERRA: 'EARTH',
  EARTH: 'EARTH',
  ARIA: 'AIR',
  AIR: 'AIR',
}

/**
 * I problemi del Cielo, come li manda il backend (`GET /api/decks/{id}` o `POST /api/decks/validate`),
 * negli avvisi della pagina, ognuno con l'azione che lo risolve: caselle vuote (V4 e V2) insieme,
 * poi gli elementi fuori da 1–3 (V8). Il frontend non ricalcola le regole: traduce soltanto.
 *
 * Gli avvisi sugli elementi si mostrano solo con tutte le creature in campo: con un Cielo a metà
 * sembrerebbe sempre sbagliato (le caselle vuote sono già dette). Quello che gli avvisi non coprono
 * (Fazione mancante, due carte per lo stesso pianeta…) resta un problema da dire a parole.
 *
 * @param problems Problemi del backend.
 * @param slots Caselle del Cielo (per sapere quali sono vuote).
 * @param balance Carte per elemento, dal backend.
 * @returns Gli avvisi e gli altri problemi.
 */
export function readProblems(
  problems: ServerProblem[],
  slots: SkySlots,
  balance: Record<string, number>,
): { warnings: SkyWarning[]; others: ServerProblem[] } {
  const warnings: SkyWarning[] = []
  const others: ServerProblem[] = []
  const missing = new Set<DeckSlot>()
  const creaturesMissing = DECK_SLOTS.some((slot) => slot !== 'ASCENDANT' && slots[slot] === null)
  for (const p of problems) {
    const element = p.element ? ELEMENT_CODES[p.element] : undefined
    switch (p.code) {
      case 'PLANET_MISSING':
        if (p.planet && p.planet in PLANET_LABELS) missing.add(p.planet as DeckSlot)
        else others.push(p)
        break
      case 'ASCENDANT_MISSING':
        missing.add('ASCENDANT')
        break
      case 'CARD_COUNT':
        // Il numero di carte sbagliato con caselle vuote è già detto da quelle
        if (!creaturesMissing) others.push(p)
        break
      case 'ELEMENT_MISSING':
        if (creaturesMissing) break
        if (element) warnings.push({ kind: 'ELEMENT_NONE', element })
        else others.push(p)
        break
      case 'ELEMENT_EXCESS':
        if (creaturesMissing) break
        if (element) {
          warnings.push({ kind: 'ELEMENT_TOO_MANY', element, count: balance[element] ?? 0 })
        } else others.push(p)
        break
      default:
        others.push(p)
    }
  }
  if (missing.size > 0) {
    const ordered = DECK_SLOTS.filter((slot) => missing.has(slot))
    warnings.unshift({ kind: 'MISSING', slots: ordered })
  }
  return { warnings, others }
}

/**
 * Un problema del backend in parole del giocatore, mai con il codice.
 *
 * @param p Il problema.
 * @returns Il testo.
 */
export function serverProblemText(p: ServerProblem): string {
  const element = p.element ? ELEMENT_CODES[p.element] : undefined
  const planet =
    p.planet && p.planet in PLANET_LABELS ? PLANET_LABELS[p.planet as PlanetCode] : p.planet
  switch (p.code) {
    case 'ASCENDANT_MISSING':
      return "Manca l'Ascendente."
    case 'CARD_COUNT':
      return 'Il Cielo deve avere 7 carte di gioco, una per pianeta.'
    case 'PLANET_MISSING':
      return `Manca la carta di ${planet ?? 'un pianeta'}.`
    case 'PLANET_DUPLICATE':
      return `Ci sono due carte per ${planet ?? 'lo stesso pianeta'}: ne serve una sola.`
    case 'ELEMENT_MISSING':
      return `Serve almeno una carta ${element ? `di ${ELEMENT_LABELS[element]}` : 'per ogni elemento'}.`
    case 'ELEMENT_EXCESS':
      return `Troppe carte ${element ? `di ${ELEMENT_LABELS[element]}` : 'dello stesso elemento'}: al massimo 3.`
    case 'FACTION_MISSING':
      return 'Scegli una Fazione: senza non puoi sfidare.'
    default:
      return 'Il Cielo non rispetta una regola del gioco.'
  }
}

/** Voci stampate sulla carta: segno, pianeta e dadi d'Aria. Il resto sono bonus del Cielo. */
const PRINTED_SOURCES = new Set(['SIGN_BASE', 'PLANET', 'AIR_ROLL'])

/**
 * I bonus che una creatura riceve nel Cielo oltre ai valori stampati (elemento, Dio, Ascendente,
 * Casa I), sommati per ATK e DEF, come li calcola l'engine (`effectiveStats`).
 *
 * @param stats Valori della creatura nel Cielo, voce per voce.
 * @returns I bonus di ATK e DEF.
 */
export function skyBonus(stats: EffectiveStatsDto): { atk: number; def: number } {
  const sum = (parts: EffectiveStatsDto['atk']) =>
    parts
      .filter((p) => !PRINTED_SOURCES.has(p.source))
      .reduce((total, p) => total + (p.delta ?? 0), 0)
  return { atk: sum(stats.atk), def: sum(stats.def) }
}

/**
 * Il valore di ATK o DEF nel Cielo, come lo calcola l'engine: la somma delle voci; con i dadi
 * d'Aria (voce senza valore) l'intervallo dei dadi spostato del resto ("8–20").
 *
 * @param parts Voci della statistica.
 * @returns Il valore da mostrare.
 */
export function skyValue(parts: EffectiveStatsDto['atk']): string {
  const known = parts.reduce((total, p) => total + (p.delta ?? 0), 0)
  const dice = parts.some((p) => p.source === 'AIR_ROLL')
  return dice ? `${AIR_DICE.min + known}–${AIR_DICE.max + known}` : String(known)
}

/**
 * Da dove vengono i bonus di una creatura nel Cielo, in parole: "Acqua +1 DEF · Poseidone +3 DEF ·
 * Casa I +2 DEF". Solo le voci oltre a quelle stampate.
 *
 * @param stats Valori nel Cielo, voce per voce.
 * @param names Come chiamare le voci: il Dio della tua Fazione, l'Ascendente, l'elemento.
 * @returns Le voci, vuoto se non ci sono bonus.
 */
export function bonusSources(
  stats: EffectiveStatsDto,
  names: { god: string | null; ascendant: string | null; element: string },
): string {
  const label = (source: string) =>
    ({
      ELEMENT: names.element,
      GOD: names.god ?? 'Fazione',
      ASCENDANT: names.ascendant ?? 'Ascendente',
      HOUSE_I: 'Casa I',
    })[source] ?? source
  const parts = [
    ...stats.atk.map((p) => ({ ...p, stat: 'ATK' })),
    ...stats.def.map((p) => ({ ...p, stat: 'DEF' })),
  ].filter((p) => !PRINTED_SOURCES.has(p.source) && p.delta)
  return parts.map((p) => `${label(p.source)} +${p.delta} ${p.stat}`).join(' · ')
}

/**
 * L'equilibrio degli elementi del backend (chiavi in italiano o in inglese) con tutti e quattro
 * gli elementi.
 *
 * @param balance Carte per elemento, dal backend.
 * @returns Le carte per elemento.
 */
export function readBalance(balance: Record<string, number>): Record<Element, number> {
  const counts: Record<Element, number> = { FIRE: 0, WATER: 0, EARTH: 0, AIR: 0 }
  for (const [key, n] of Object.entries(balance)) {
    const element = ELEMENT_CODES[key]
    if (element) counts[element] = n
  }
  return counts
}
