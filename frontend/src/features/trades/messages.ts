import { plural } from '@/lib/plural'
import { daysAgoLabel, shortDateLabel } from '@/lib/dates'
import type { IconName } from '@/components/ui/Icon'
import type { Trade } from '@/features/trades/types'

/** Testi della sezione Scambi (tavole Scambi, -Inviati, -Conclusi, -Vuota, -Tavolo, -Proposta). */
export const TRADES_COPY = {
  title: 'Scambi',
  tabs: { received: 'Ricevuti', sent: 'Inviati', closed: 'Conclusi' },
  propose: 'Proponi uno scambio',
  toAnswer: 'Da rispondere',
  latest: 'Ultimi scambi',
  allClosed: 'Tutti i conclusi',
  pendingSection: 'In attesa di risposta',
  redoSection: 'Da rifare',
  history: 'Storico',
  give: 'Dai',
  receive: 'Ricevi',
  answer: 'Rispondi',
  withdraw: 'Ritira',
  redo: 'Rifai',
  repropose: 'Riproponi',
  outcome: 'Esito',
  allOutcomes: 'Tutti',
  actionFailed: 'Non è andata: riprova tra poco.',
  emptyTable: {
    title: 'Il tavolo è vuoto',
    text: 'Nessuno ti ha proposto uno scambio.',
    /** Su telefono non si mostra: lo dice già «Scambia con», subito sotto. */
    copies: (copies: number) => `Hai ${plural(copies, 'copia', 'copie')} da scambiare.`,
  },
  emptySent: 'Non hai proposte in attesa.',
  emptyClosed: 'Non hai ancora concluso scambi.',
  receivedAgo: (iso: string) => `ricevuta ${daysAgoLabel(iso)}`,
  /* Pannello "Scambia con" */
  tradeWith: 'Scambia con',
  myCopies: (n: number) => `${plural(n, 'copia', 'copie')} da scambiare`,
  myCopiesHint: 'i tuoi doppioni, fuori dal Cielo',
  noCopies: 'Nessuna copia da scambiare',
  noCopiesHint: 'le carte nel Cielo e il Sole del primo cielo restano tue',
  search: 'Cerca tra i tuoi amici',
  friends: 'I tuoi amici',
  noFriends: 'Gli scambi si fanno tra amici.',
  noFriendsHint: 'Aggiungi qualcuno dalla pagina Amici, poi proponigli uno scambio da qui.',
  goToFriends: 'Vai agli amici',
  noFriendMatch: 'Nessun amico con questo nome.',
  proposeTo: 'Proponi',
  pendingWith: 'In attesa',
} as const

/** Come si mostra lo stato di uno scambio: icona e nome (mai solo il colore) e il tono. */
export interface TradeStatusView {
  icon: IconName
  label: string
  tone: 'success' | 'danger' | 'warning' | 'muted' | 'gold'
  /** Spiegazione con la data, per le righe degli inviati e dello storico. */
  detail: string
}

/**
 * Stato di uno scambio per le righe (tavole Scambi-Inviati e -Conclusi).
 *
 * @param trade Scambio.
 * @returns Icona, nome, tono e spiegazione.
 */
export function tradeStatusView(trade: Trade): TradeStatusView {
  const who = trade.counterpart.nickname
  const when = shortDateLabel(trade.createdAt)
  switch (trade.status) {
    case 'PENDING':
      return {
        icon: 'scadenza',
        label: 'In attesa',
        tone: 'muted',
        detail: `inviata ${daysAgoLabel(trade.createdAt)}`,
      }
    case 'COMPLETED':
      return { icon: 'conferma', label: 'Concluso', tone: 'success', detail: when }
    case 'DECLINED':
      return {
        icon: 'chiudi',
        label: 'Rifiutato',
        tone: 'danger',
        detail:
          trade.direction === 'SENT'
            ? `${who} ha rifiutato · ${when}`
            : `l'hai rifiutato · ${when}`,
      }
    case 'WITHDRAWN':
      return {
        icon: 'indietro',
        label: 'Ritirato',
        tone: 'muted',
        detail:
          trade.direction === 'SENT'
            ? `l'hai ritirato tu · ${when}`
            : `${who} l'ha ritirato · ${when}`,
      }
    case 'EXPIRED':
      return {
        icon: 'scadenza',
        label: 'Scaduto',
        tone: 'muted',
        detail: `nessuna risposta · ${when}`,
      }
    case 'INVALID':
      return {
        icon: 'avviso',
        label: 'Non più valido',
        tone: 'warning',
        detail: `una carta non c'era più · ${when}`,
      }
  }
}
