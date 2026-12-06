import { parseApiDate } from '@/lib/dates'
import { plural } from '@/lib/plural'

const LONG_DATE = new Intl.DateTimeFormat('it-IT', {
  day: 'numeric',
  month: 'long',
  year: 'numeric',
})

/** Testi del Profilo e del Profilo pubblico (tavole Profilo, Profilo-Pubblico). */
export const PROFILE_COPY = {
  /** @param iso Data di iscrizione. */
  joined: (iso: string) => `Astromante dal ${LONG_DATE.format(parseApiDate(iso))}`,
  stats: {
    label: 'Partite giocate',
    played: 'partite',
    wins: 'vittorie',
    losses: 'sconfitte',
    /** @param n Pareggi. */
    draws: (n: number) => (n === 1 ? 'pareggio' : 'pareggi'),
    rate: 'vittorie su partite',
  },
  showcase: 'Vetrina',
  edit: 'Modifica',
  editLabel: 'Modifica la vetrina',
  /** La vetrina non è ancora stata scelta: si vedono le carte più rare. */
  rarest: 'Le tue carte più rare, finché non scegli tu cosa mostrare.',
  chooseCards: 'Scegli le carte da mostrare',
  emptyOwn: 'La vetrina si riempie con le carte che trovi nei pacchetti e negli scambi.',
  freeSlot: 'Posto libero in vetrina',
  /** @param nickname Il giocatore. */
  emptyPublic: (nickname: string) => `${nickname} non ha ancora scelto le carte da mostrare.`,
  dialog: {
    title: 'La tua vetrina',
    /** @param max Carte massime. */
    text: (max: number) =>
      `Scegli fino a ${max} carte da mostrare a chi apre il tuo profilo. Compaiono nell'ordine in cui le scegli.`,
    /** @param n Scelte. @param max Massimo. */
    count: (n: number, max: number) => `${n} di ${max} scelte`,
    full: "Vetrina piena: togli una carta per sceglierne un'altra.",
    clear: 'Svuota',
    cancel: 'Annulla',
    save: 'Salva',
    saved: 'Vetrina salvata',
    notOwned: 'Una carta non è più tua: la vetrina si è aggiornata, riprova.',
    failed: 'Non siamo riusciti a salvare la vetrina. Controlla la connessione e riprova.',
  },
  publicEyebrow: 'Profilo pubblico',
  challenge: 'Sfida',
  /** C'è già una sfida in attesa tra voi: porta a quella. */
  pendingChallenge: 'Sfida in attesa',
  proposeTrade: 'Proponi uno scambio',
  /**
   * @param nickname L'altro giocatore.
   * @param h Vittorie, sconfitte e pareggi tuoi contro di lui.
   */
  headToHead: (nickname: string, h: { wins: number; losses: number; draws: number }) => ({
    lead: `Tu contro ${nickname}:`,
    score: [
      plural(h.wins, 'vittoria', 'vittorie'),
      plural(h.losses, 'sconfitta', 'sconfitte'),
      ...(h.draws > 0 ? [plural(h.draws, 'pareggio', 'pareggi')] : []),
    ].join(' · '),
  }),
  neverPlayed: (nickname: string) => `Non hai ancora giocato contro ${nickname}.`,
  notFound: {
    title: 'Nessun Astromante con questo nome',
    text: 'Forse ha cambiato nickname. Cercalo tra gli amici o tra i giocatori recenti.',
    back: 'Vai agli amici',
  },
} as const

/** Come si dice "le creature di quell'elemento": di Fuoco, d'Acqua, di Terra, d'Aria. */
const OF_ELEMENT = { FIRE: 'di Fuoco', WATER: "d'Acqua", EARTH: 'di Terra', AIR: "d'Aria" } as const

/** Testi della pagina Fazione (X06, tavole Fazione e Fazione-Chiusa). */
export const FACTION_COPY = {
  title: 'Fazione',
  hint: 'Il Dio dà il suo potere alle creature del suo elemento nel tuo Cielo.',
  /** @param left "2 giorni" o "5 ore". */
  open: (left: string) => ({ lead: 'Luna piena:', text: 'puoi cambiare Fazione per', left }),
  /** @param days Giorni alla prossima luna piena. */
  closed: (days: number) => ({
    text: 'Potrai cambiare Fazione alla prossima luna piena,',
    left: days <= 0 ? 'oggi' : `tra ${plural(days, 'giorno', 'giorni')}`,
  }),
  /** @param days Giorni alla prossima luna piena, `null` se non si sa. */
  changed: (days: number | null) => ({
    text:
      days === null
        ? 'Hai già cambiato Fazione: potrai cambiarla di nuovo alla prossima luna piena.'
        : 'Hai già cambiato Fazione: potrai cambiarla di nuovo alla prossima luna piena,',
    left: days === null ? '' : days <= 0 ? 'oggi' : `tra ${plural(days, 'giorno', 'giorni')}`,
  }),
  /** @param n Giorni rimasti. */
  daysLeft: (n: number) => (n === 1 ? 'altro 1 giorno' : `altri ${n} giorni`),
  /** @param n Ore rimaste. */
  hoursLeft: (n: number) => (n === 1 ? "un'altra ora" : `altre ${n} ore`),
  yours: 'La tua Fazione',
  chosen: 'Scelta',
  /** @param god Nome del Dio. */
  choose: (god: string) => `Scegli ${god}`,
  /** @param god Nome del Dio. */
  chooseLabel: (god: string) => `Scegli ${god} come nuova Fazione`,
  /** @param god Nome del Dio. */
  stay: (god: string) => `Resta con ${god}`,
  /** @param god Nome del Dio. */
  impactTitle: (god: string) => `Se scegli ${god}, nei tuoi Cieli`,
  /** @param current Il Dio di adesso. */
  warning: (current: string) =>
    `Fino alla prossima luna piena non potrai cambiare di nuovo. Le sfide già inviate restano con ${current}.`,
  /** @param n Creature. @param element Elemento. */
  creatures: (n: number, element: keyof typeof OF_ELEMENT) =>
    `${plural(n, 'creatura', 'creature')} ${OF_ELEMENT[element]}`,
  /** @param n Creature (per il verbo). */
  lose: (n: number) => (n === 1 ? 'perde' : 'perdono'),
  /** @param n Creature (per il verbo). */
  gain: (n: number) => (n === 1 ? 'guadagna' : 'guadagnano'),
  noChange: 'nessuna creatura cambia',
  /** @param atk Bonus ATK. @param def Bonus DEF. */
  bonus: (atk: number, def: number) =>
    [atk > 0 ? `+${atk} ATK` : '', def > 0 ? `+${def} DEF` : ''].filter(Boolean).join(' e '),
  /** @param god Nome del Dio. */
  done: (god: string) => `Ora sei con ${god}`,
  doneText: 'Il nuovo potere vale per le sfide che invii da adesso.',
  errors: {
    FACTION_WINDOW_CLOSED: 'La luna piena è finita: la finestra di cambio si è chiusa.',
    FACTION_ALREADY_CHANGED: 'Hai già cambiato Fazione in questa luna piena.',
    failed: 'Non siamo riusciti a cambiare Fazione. Controlla la connessione e riprova.',
  },
} as const
