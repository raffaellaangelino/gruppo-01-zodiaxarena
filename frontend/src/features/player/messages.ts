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
