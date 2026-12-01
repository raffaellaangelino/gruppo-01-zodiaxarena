import { shortDateLabel } from '@/lib/dates'

/**
 * "amici da oggi", "amici da ieri", "amici dal 28 nov", "amici dall'8 dic" (l'apostrofo davanti
 * ai numeri che si leggono con la vocale: 1, 8, 11).
 *
 * @param iso Data in cui l'amicizia è stata accettata.
 * @returns Il testo.
 */
export function friendsSinceLabel(iso: string): string {
  const date = shortDateLabel(iso)
  if (date === 'oggi' || date === 'ieri') return `amici da ${date}`
  return /^(1|8|11) /.test(date) ? `amici dall'${date}` : `amici dal ${date}`
}

/** I testi della pagina Amici. */
export const FRIENDS_COPY = {
  title: 'Amici',
  friendsCount: (n: number) => (n === 1 ? '1 amico' : `${n} amici`),
  noFriends: 'Ancora nessun amico.',
  noFriendsHint:
    'Cerca un giocatore per nome e chiedigli l’amicizia: con gli amici puoi scambiare le carte.',
  requests: 'Richieste',
  received: 'Ricevute',
  sent: 'Inviate',
  noRequests: 'Nessuna richiesta in attesa.',
  search: 'Trova un giocatore',
  searchLabel: 'Cerca un giocatore per nome',
  searchMin: 'Scrivi almeno 3 lettere.',
  searchFailed: 'La ricerca non risponde: riprova tra poco.',
  noResults: 'Nessun giocatore con questo nome.',
  recent: 'Giocatori recenti',
  searchHint: 'Scrivi il nome di chi vuoi aggiungere.',
  add: 'Aggiungi',
  accept: 'Accetta',
  decline: 'Rifiuta',
  withdraw: 'Ritira',
  remove: 'Rimuovi',
  isFriend: 'Amico',
  requestSent: 'Richiesta inviata',
  removeTitle: (name: string) => `Rimuovere ${name} dagli amici?`,
  removeText: 'Non potrete più scambiare carte, finché non tornate amici.',
  cancel: 'Annulla',
  changed: 'Nel frattempo qualcosa è cambiato: la lista è aggiornata.',
  failed: 'Non è andata: riprova tra poco.',
  toast: {
    sent: (name: string) => `Richiesta inviata a ${name}`,
    accepted: (name: string) => `Tu e ${name} siete amici`,
    acceptedText: 'Ora potete scambiare le carte.',
    declined: (name: string) => `Richiesta di ${name} rifiutata`,
    withdrawn: (name: string) => `Richiesta a ${name} ritirata`,
    removed: (name: string) => `${name} non è più tra i tuoi amici`,
  },
}
