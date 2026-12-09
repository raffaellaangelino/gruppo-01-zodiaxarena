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
  /** Telefono: le schede in cima alla pagina. */
  tabs: { label: 'Missioni per periodo', day: 'Oggi', week: 'Settimana', special: 'Speciali' },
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

/** I testi del mazzo natale (missione una tantum, `GET /api/missions/natal`). */
export const NATAL_COPY = {
  title: 'Mazzo natale',
  once: 'Una volta sola',
  intro:
    'Le 8 carte del cielo in cui sei nato: Sole, Luna, i cinque pianeti e il tuo Ascendente. Riuniscile nella collezione, in qualsiasi Casa.',
  discover: 'Scopri il tuo mazzo natale',
  missing: 'Ti mancano',
  allOwned: 'Le hai tutte',
  completed: (credits: number) => `Completato · ${credits} crediti ricevuti`,
  loadFailed: 'Non riusciamo a caricare il mazzo natale.',
  retry: 'Riprova',
  // Finestra
  dialogTitle: 'Il tuo mazzo natale',
  dialogText:
    'Lo calcoliamo dal cielo del giorno in cui sei nato. Data e ora servono solo per il calcolo: non le salviamo, restano solo le carte.',
  dateHint: (sun: string) => `La data del tuo Sole in ${sun}, quella dell’iscrizione.`,
  dateMismatch: (sun: string) =>
    `Questa data non dà il Sole in ${sun}, il segno con cui ti sei iscritto. Controlla giorno e mese.`,
  dateIncomplete: 'Scegli giorno, mese e anno.',
  dateFuture: 'Questa data non è ancora arrivata: controlla l’anno.',
  time: 'Ora di nascita',
  timeHint: 'Facoltativa: sposta soprattutto la Luna. Se non la sai, usiamo mezzogiorno.',
  ascendant: 'Ascendente',
  ascendantPlaceholder: 'Scegli il segno',
  ascendantHint:
    'Il segno che sorgeva quando sei nato. Se non lo sai, si calcola con ora e luogo di nascita.',
  ascendantMissing: 'Scegli il segno del tuo Ascendente.',
  cancel: 'Annulla',
  seeCards: 'Vedi le carte',
  back: 'Indietro',
  confirm: 'Conferma',
  previewOwned: (owned: number, total: number, credits: number) =>
    owned === total
      ? `Le hai già tutte: confermando ricevi subito ${credits} crediti.`
      : `Ne hai già ${owned} su ${total}. Quando le avrai tutte ricevi ${credits} crediti.`,
  final: 'È una scelta definitiva: dopo la conferma queste carte non si possono cambiare.',
  network: 'Non riusciamo a raggiungere il server. Controlla la connessione e riprova.',
  server: 'Qualcosa non ha funzionato. Riprova tra poco.',
  done: 'Mazzo natale scelto',
  doneText: 'Lo trovi nelle Missioni: ogni carta che trovi si accende.',
  doneComplete: (credits: number) => `Mazzo natale completo: +${credits} crediti`,
  alreadySet: 'Il tuo mazzo natale era già stato scelto',
} as const
