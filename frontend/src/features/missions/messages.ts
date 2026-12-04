import { parseApiDate } from '@/lib/dates'

const HOUR_MS = 60 * 60 * 1000

/** Giorno della settimana, in minuscolo ("lunedì"). */
const WEEKDAY = new Intl.DateTimeFormat('it-IT', { weekday: 'long' })
/** Giorno e mese brevi ("31 dic"), nel fuso dei premi (UTC, come il backend). */
const DAY_MONTH = new Intl.DateTimeFormat('it-IT', {
  day: 'numeric',
  month: 'short',
  timeZone: 'UTC',
})

/**
 * Quando si rinnovano le missioni di un periodo: "tra 6 ore", "tra meno di un'ora", oppure il
 * giorno della settimana se manca più di un giorno ("lunedì").
 *
 * @param iso `renewsAt` del periodo.
 * @param now Istante di riferimento.
 * @returns Il testo, da mettere dopo "Si rinnovano".
 */
export function renewsLabel(iso: string, now: number): string {
  const left = parseApiDate(iso) - now
  if (left <= HOUR_MS) return 'tra meno di un’ora'
  if (left < 24 * HOUR_MS) {
    const hours = Math.round(left / HOUR_MS)
    return hours === 1 ? 'tra 1 ora' : `tra ${hours} ore`
  }
  return WEEKDAY.format(parseApiDate(iso))
}

/**
 * L'ultimo giorno di un periodo, per l'evento del mese: il giorno prima del rinnovo ("31 dic").
 *
 * @param iso `renewsAt` del periodo.
 * @returns Il giorno e il mese.
 */
export function lastDayLabel(iso: string): string {
  return DAY_MONTH.format(parseApiDate(iso) - 1)
}

/** I testi della pagina Missioni. */
export const MISSIONS_COPY = {
  title: 'Missioni',
  daily: 'Del giorno',
  weekly: 'Della settimana',
  special: 'Sfida speciale',
  monthly: 'Evento del mese',
  renew: 'Si rinnovano',
  renewOne: 'Si rinnova',
  until: 'Fino al',
  done: 'Fatta',
  progress: (title: string, done: number, total: number) => `${title}: ${done} su ${total}`,
  rewardLabel: (n: number) => `${n} crediti`,
  ascendant: (sign: string) => `Ascendente ${sign}`,
  ascendantFirst: 'la prima volta in questa stagione',
  ascendantClaimed: 'Ascendente della stagione già ricevuto',
  rewardedToday: 'Sfide premiate oggi',
  rulesText:
    'Avanzano solo le sfide premiate, le prime 5 del giorno e una per avversario. I crediti arrivano da soli.',
  newChallenge: 'Nuova sfida',
  empty: 'Nessuna missione in questo periodo.',
}
