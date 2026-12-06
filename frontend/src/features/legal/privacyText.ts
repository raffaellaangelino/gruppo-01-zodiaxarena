/**
 * Il testo dell'informativa privacy, uguale nella pagina pubblica (`/privacy`) e in quella del
 * gioco (`/impostazioni/privacy`). Provvisorio: l'informativa la scrive il team con il consulente
 * legale.
 */
export const PRIVACY_PLACEHOLDER =
  'Testo dell’informativa, a cura del team. Paragrafi brevi, una sola idea per paragrafo, termini spiegati la prima volta che compaiono.'

/** Le sezioni dell'informativa, nell'ordine. */
export const PRIVACY_SECTIONS: { id: string; title: string; lead?: string }[] = [
  { id: 'chi-tratta-i-dati', title: 'Chi tratta i tuoi dati' },
  {
    id: 'dati-raccolti',
    title: 'Quali dati raccogliamo',
    lead: 'Email, nickname, le tue carte, i tuoi Cieli, le partite e gli scambi.',
  },
  {
    id: 'data-di-nascita',
    title: 'La data di nascita',
    lead: 'Ci serve per calcolare il tuo segno.',
  },
  { id: 'conservazione', title: 'Per quanto tempo' },
  { id: 'diritti', title: 'I tuoi diritti' },
  { id: 'contatti', title: 'Contatti' },
]

/** Quando è stata aggiornata l'informativa. */
export const PRIVACY_UPDATED = 'Ultimo aggiornamento: da definire'
