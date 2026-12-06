import { ApiError } from '@/lib/http'

/** Testi del backoffice. */
export const BACKOFFICE_COPY = {
  pill: 'Backoffice',
  admin: 'admin',
  backToGame: 'Torna al gioco',
  tabs: { cards: 'Carte', ascendants: 'Ascendenti' },
  menu: 'Backoffice',
  menuDetail: 'Carte e Ascendenti',
  catalog: {
    title: 'Catalogo',
    ascendantsTitle: 'Ascendenti',
    /** @param creatures Creature. @param ascendants Ascendenti. @param off Tolte. */
    summary: (creatures: number, ascendants: number, off: number) =>
      `${creatures} carte e ${ascendants} Ascendenti` +
      (off > 0 ? ` · ${off} tolte dal catalogo` : ''),
    newCard: 'Nuova carta',
    newAscendant: 'Nuovo Ascendente',
    search: 'Cerca per nome o numero',
    planet: 'Pianeta',
    sign: 'Segno',
    element: 'Elemento',
    state: 'Stato',
    all: 'tutti',
    allStates: 'tutte',
    active: 'Nel catalogo',
    inactive: 'Tolta',
    /** @param shown Mostrate. @param total Totale. */
    count: (shown: number, total: number) => `${shown} di ${total}`,
    empty: 'Nessuna carta con questi filtri.',
    reset: 'Azzera i filtri',
    columns: {
      number: 'N°',
      card: 'Carta',
      tier: 'Rarità',
      element: 'Elemento',
      house: 'Casa',
      stats: 'Valori',
      state: 'Stato',
    },
    edit: 'Modifica',
    airDice: '2d4 × 2',
  },
  card: {
    catalog: 'Catalogo',
    ascendants: 'Ascendenti',
    newCreature: 'Nuova carta',
    newAscendant: 'Nuovo Ascendente',
    unsaved: 'Modifiche non salvate',
    cancel: 'Annulla',
    save: 'Salva',
    saved: 'Carta salvata',
    created: 'Carta creata',
    type: 'Tipo',
    planet: 'Pianeta',
    sign: 'Segno',
    house: 'Casa',
    houseOne: 'I · Il sé · +2 DEF all’ingresso',
    tier: 'Rarità',
    tierHint: 'Deriva dal pianeta',
    element: 'Elemento',
    elementHint: 'Deriva dal segno',
    number: 'Numero',
    numberHint: 'Il numero stampato sulla carta, es. 025',
    image: 'File dell’illustrazione',
    imageHint: 'Il nome del file fra le illustrazioni del gioco, es. za-025-marte-ariete.png',
    imageMissing:
      'Non c’è un’illustrazione con questo nome nel gioco: la carta si vedrà con il dorso finché il file non viene aggiunto.',
    stats: 'Valori',
    statsHint: 'Li calcola il server dal segno e dal pianeta (regolamento): qui non si scrivono.',
    preview: 'Anteprima',
    previewSmall: 'Come appare nell’album e nel Cielo',
    choose: 'Scegli',
    active: 'Nel catalogo',
    inactiveNote:
      'Tolta dal catalogo: non si trova nei pacchetti e non si vede nell’album di chi non ce l’ha. Chi la possiede la tiene.',
    deactivate: 'Togli dal catalogo',
    deactivateText:
      'Chi la possiede la tiene, e resta nei Cieli e nello storico. Non uscirà più dai pacchetti e non si vedrà nell’album di chi non ce l’ha.',
    deactivated: 'Carta tolta dal catalogo',
    restore: 'Rimetti nel catalogo',
    restored: 'Carta rimessa nel catalogo',
    notFound: 'Questa carta non c’è nel catalogo.',
    required: {
      missing: 'Scegli segno e pianeta e scrivi numero e file dell’illustrazione.',
    },
  },
} as const

/**
 * Il messaggio per il giocatore di un errore del backoffice sulle carte. Il backend spiega in
 * inglese perché una carta serve al gioco: qui diventa italiano.
 *
 * @param error L'errore.
 * @returns Il testo.
 */
export function cardErrorMessage(error: unknown): string {
  if (!(error instanceof ApiError)) return 'Qualcosa non ha funzionato. Riprova tra poco.'
  if (error.isNetworkError) return 'Il server non risponde: riprova tra poco.'
  const message = error.message
  switch (error.code) {
    case 'CARD_DEFINITION_ALREADY_EXISTS':
      return 'Esiste già una carta con questo pianeta e questo segno (anche se tolta dal catalogo): modifica quella.'
    case 'INVALID_CARD_DEFINITION':
      return 'Una Creatura ha pianeta e Casa; un Ascendente non ha né pianeta né Casa.'
    case 'CARD_REQUIRED_BY_GAME': {
      if (/Sun cards/i.test(message))
        return 'Non si può togliere: i Soli si regalano a ogni nuovo giocatore.'
      if (/Ermes/i.test(message)) return 'Non si può togliere: è nel mazzo di allenamento di Ermes.'
      if (/ascendant is needed/i.test(message))
        return 'Non si può togliere: serve almeno un Ascendente nel catalogo per i nuovi giocatori.'
      const pack = /Last active (\w+) card of pack (\w+)/i.exec(message)
      if (pack)
        return `Non si può togliere: è l’ultima carta di questa rarità nel pacchetto ${pack[2]}.`
      return 'Non si può togliere: il gioco ne ha bisogno.'
    }
    default:
      return 'Qualcosa non ha funzionato. Riprova tra poco.'
  }
}
