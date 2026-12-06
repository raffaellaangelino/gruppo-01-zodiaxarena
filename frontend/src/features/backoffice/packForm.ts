import type { BackofficePack, BackofficePackInput } from '@/features/backoffice/api'
import type { SlotType, StarTier } from '@/features/shop/types'

/** Tipi di slot nell'ordine dell'apertura (come nei pacchetti del backend). */
export const SLOT_ORDER: SlotType[] = ['COMMON', 'RARE', 'EPIC', 'LEGENDARY', 'ASCENDANT', 'STAR']

/** Cosa può uscire dalla Stella, con il colore della rarità per la barra. */
export const STAR_TIERS: { tier: StarTier; label: string; color: string }[] = [
  { tier: 'RARE', label: 'Rara', color: 'bg-tier-rara' },
  { tier: 'EPIC', label: 'Epica', color: 'bg-tier-epica' },
  { tier: 'LEGENDARY', label: 'Leggendaria', color: 'bg-tier-leggendaria' },
  { tier: 'ASCENDANT', label: 'Ascendente', color: 'bg-tier-ascendente' },
]

/** Il modulo del pacchetto: numeri e date come testo, come li tengono i campi. */
export interface PackForm {
  code: string
  name: string
  role: string
  price: string
  purchaseLimit: BackofficePack['purchaseLimit']
  /** `AAAA-MM-GG` oppure vuoto (subito). */
  release: string
  sortOrder: string
  counts: Record<SlotType, number>
  /** Percentuali della Stella. */
  odds: Record<StarTier, string>
}

const pad = (n: number) => String(n).padStart(2, '0')

/** Data per il campo (`AAAA-MM-GG`, ora locale) da un istante del backend. */
export const toDateInput = (iso: string | null) => {
  if (!iso) return ''
  const d = new Date(iso)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** Percentuale leggibile da una probabilità del backend (0.08 → "8"). */
const toPercent = (p: number) => String(+(p * 100).toFixed(2))

/**
 * Il modulo di un pacchetto, o di uno nuovo.
 *
 * @param pack Il pacchetto; `null` per uno nuovo.
 * @param nextOrder Posizione proposta per uno nuovo (l'ultima).
 */
export function packFormOf(pack: BackofficePack | null, nextOrder: number): PackForm {
  const counts: Record<SlotType, number> = {
    COMMON: 0,
    RARE: 0,
    EPIC: 0,
    LEGENDARY: 0,
    ASCENDANT: 0,
    STAR: 0,
  }
  pack?.slots.forEach((s) => (counts[s.slotType] += 1))
  const odds = { RARE: '0', EPIC: '0', LEGENDARY: '0', ASCENDANT: '0' }
  pack?.starOdds.forEach((o) => (odds[o.rarity] = toPercent(o.probability)))
  return {
    code: pack?.code ?? '',
    name: pack?.name ?? '',
    role: pack?.role ?? '',
    price: pack ? String(pack.price) : '',
    purchaseLimit: pack?.purchaseLimit ?? 'NONE',
    release: toDateInput(pack?.releasedAt ?? null),
    sortOrder: String(pack?.sortOrder ?? nextOrder),
    counts,
    odds,
  }
}

/** La struttura come lista di slot, nell'ordine dell'apertura. */
export const slotsOf = (counts: Record<SlotType, number>): SlotType[] =>
  SLOT_ORDER.flatMap((type) => Array<SlotType>(counts[type]).fill(type))

/** Somma delle percentuali, arrotondata ai centesimi. */
export const oddsSum = (odds: Record<StarTier, string>) =>
  +STAR_TIERS.reduce((sum, { tier }) => sum + (Number(odds[tier]) || 0), 0).toFixed(2)

/** Tono dell'etichetta per ogni stato. */
export const PACK_TONE = { onSale: 'success', scheduled: 'warning', retired: 'muted' } as const

/** Stato di un pacchetto. */
export type PackState = 'onSale' | 'scheduled' | 'retired'

/** In vendita, programmato (uscita futura) o ritirato. */
export function packStateOf(pack: BackofficePack, now: number): PackState {
  if (!pack.active) return 'retired'
  if (pack.releasedAt && Date.parse(pack.releasedAt) > now) return 'scheduled'
  return 'onSale'
}

/**
 * Cosa manca per salvare, oppure `null`.
 *
 * @returns Il primo problema, in parole.
 */
export function packProblem(form: PackForm, messages: Record<string, string>): string | null {
  const price = Number(form.price)
  const order = Number(form.sortOrder)
  if (form.name.trim() === '') return messages.missingName
  if (!/^[A-Z0-9_]+$/.test(form.code.trim())) return messages.missingCode
  if (!Number.isInteger(price) || price <= 0) return messages.missingPrice
  if (!Number.isInteger(order) || order < 0) return messages.missingOrder
  if (slotsOf(form.counts).length === 0) return messages.missingCards
  if (form.counts.STAR > 0 && Math.abs(oddsSum(form.odds) - 100) >= 0.005)
    return messages.missingOdds
  return null
}

/**
 * I dati da mandare al backend.
 *
 * @param pack Il pacchetto salvato (per tenere data e stato se non cambiano); `null` se nuovo.
 */
export function packInputOf(
  form: PackForm,
  pack: BackofficePack | null,
  initialRelease: string,
): BackofficePackInput {
  const slots = slotsOf(form.counts)
  const hasStar = form.counts.STAR > 0
  return {
    code: form.code.trim(),
    name: form.name.trim(),
    role: form.role.trim() || null,
    price: Number(form.price),
    purchaseLimit: form.purchaseLimit,
    // Data non toccata: si rimanda quella del backend, senza passare dal fuso orario
    releasedAt:
      form.release === initialRelease
        ? (pack?.releasedAt ?? null)
        : form.release
          ? new Date(`${form.release}T00:00:00`).toISOString()
          : null,
    active: pack?.active ?? true,
    sortOrder: Number(form.sortOrder),
    slots: slots.map((slotType, i) => ({ slotNumber: i + 1, slotType })),
    starOdds: hasStar
      ? STAR_TIERS.map(({ tier }) => ({
          rarity: tier,
          probability: Math.round((Number(form.odds[tier]) || 0) * 100) / 10000,
        }))
      : [],
  }
}
