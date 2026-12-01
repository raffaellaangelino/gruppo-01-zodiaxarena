import { matchPath, PATHS, tradeProposalPath } from '@/app/paths'
import type { IconName } from '@/components/ui/Icon'
import type { Challenge } from '@/features/challenges/types'
import type { FriendRequest } from '@/features/friends/types'
import type { Trade } from '@/features/trades/types'
import { parseApiDate } from '@/lib/dates'

/** Una notifica: cosa è successo, quando e, se c'è, cosa fare. */
export interface GameNotification {
  /** Stabile per lo stesso evento: serve a ricordare se l'hai già letta. */
  id: string
  icon: IconName
  /** Il giocatore coinvolto, in grassetto nel testo. */
  who: string
  /** Il resto della frase, dopo il nome. */
  text: string
  /** Data e ora dell'evento (come le manda il backend). */
  at: string
  action?: { label: string; to: string }
  /**
   * L'ha fatto l'altro giocatore (ti sfida, ha accettato, ha rifiutato): solo questi diventano anche
   * un avviso a comparsa quando arrivano mentre giochi. Ciò che segue una tua azione no: l'avviso
   * della tua azione c'è già.
   */
  byOther: boolean
}

/** Quante notifiche al massimo nel pannello. */
const LIMIT = 30

/**
 * Le notifiche ricavate dai dati veri che il gioco ha già (sfide e scambi), finché il backend
 * non ha le sue (contratto §11). Stesse frasi della tavola Notifiche; ogni evento ha l'azione che
 * serve, se ce n'è una. Dalla più recente.
 *
 * @param toPlay Sfide da giocare (ricevute in attesa e partite non ancora viste).
 * @param sent Sfide inviate.
 * @param received Scambi ricevuti.
 * @param closed Scambi chiusi.
 * @param friendRequests Richieste d'amicizia ricevute, in attesa.
 * @param limit Quante al massimo (il pannello ne mostra {@link LIMIT}; gli avvisi le guardano tutte).
 * @returns Le notifiche.
 */
export function notificationsFrom(
  toPlay: Challenge[],
  sent: Challenge[],
  received: Trade[],
  closed: Trade[],
  friendRequests: FriendRequest[] = [],
  limit = LIMIT,
): GameNotification[] {
  const list: GameNotification[] = []
  for (const r of friendRequests)
    list.push({
      id: `amicizia-${r.id}`,
      byOther: true,
      icon: 'gruppo',
      who: r.other.nickname,
      text: 'ti chiede l’amicizia.',
      at: r.createdAt,
      action: { label: 'Rispondi', to: PATHS.friends },
    })
  for (const c of toPlay) {
    const who = c.opponent.nickname
    if (c.status === 'PENDING' && c.direction === 'RECEIVED')
      list.push({
        id: `sfida-${c.id}`,
        byOther: true,
        icon: 'sfide',
        who,
        text: 'ti sfida. Accetta o rifiuta.',
        at: c.createdAt,
        action: { label: 'Gioca', to: PATHS.challenges },
      })
    if (c.status === 'PLAYED' && c.matchId !== null)
      list.push({
        id: `partita-${c.matchId}`,
        byOther: c.direction === 'SENT',
        icon: 'rotolo',
        who,
        text: c.direction === 'SENT' ? 'ha accettato. Il Rotolo è pronto.' : 'la partita è pronta.',
        at: c.createdAt,
        action: { label: 'Guarda', to: matchPath(c.matchId) },
      })
  }
  for (const c of sent) {
    const who = c.opponent.nickname
    if (c.status === 'DECLINED')
      list.push({
        id: `sfida-${c.id}-no`,
        byOther: true,
        icon: 'sfide',
        who,
        text: 'ha rifiutato la sfida.',
        at: c.createdAt,
      })
    if (c.status === 'EXPIRED')
      list.push({
        id: `sfida-${c.id}-scaduta`,
        byOther: false,
        icon: 'scadenza',
        who,
        text: 'non ha risposto: la sfida è scaduta.',
        at: c.createdAt,
      })
  }
  for (const t of received.filter((t) => t.status === 'PENDING')) {
    const n = t.receive.reduce((s, c) => s + c.quantity, 0)
    const m = t.give.reduce((s, c) => s + c.quantity, 0)
    list.push({
      id: `scambio-${t.id}`,
      byOther: true,
      icon: 'scambi',
      who: t.counterpart.nickname,
      text: `ti propone uno scambio: ${n} ${n === 1 ? 'carta' : 'carte'} contro ${m}.`,
      at: t.createdAt,
      action: { label: 'Rispondi', to: tradeProposalPath(t.id) },
    })
  }
  for (const t of closed) {
    const who = t.counterpart.nickname
    const mine = t.direction === 'SENT'
    const base = { icon: 'scambi' as IconName, who, at: t.createdAt, byOther: true }
    if (t.status === 'COMPLETED')
      list.push({
        ...base,
        id: `scambio-${t.id}-ok`,
        byOther: mine,
        text: mine ? 'ha accettato il tuo scambio.' : 'ha concluso lo scambio con te.',
        action: { label: 'Collezione', to: PATHS.collection },
      })
    if (t.status === 'DECLINED' && mine)
      list.push({ ...base, id: `scambio-${t.id}-no`, text: 'ha rifiutato il tuo scambio.' })
    if (t.status === 'WITHDRAWN' && !mine)
      list.push({ ...base, id: `scambio-${t.id}-ritirato`, text: 'ha ritirato la sua proposta.' })
    if (t.status === 'INVALID')
      list.push({
        ...base,
        id: `scambio-${t.id}-invalido`,
        byOther: false,
        text: 'lo scambio non è più valido: una carta non c’era più.',
      })
  }
  return list.sort((a, b) => parseApiDate(b.at) - parseApiDate(a.at)).slice(0, limit)
}

/** Per quanti giorni una notifica resta nel pannello: oltre, sparisce da sola. */
export const KEEP_DAYS = 7

/** Insiemi di notifiche ricordati su questo dispositivo, per giocatore: lette e rimosse. */
const key = (kind: 'lette' | 'tolte', playerId: number) => `za.notifiche.${kind}.${playerId}`

function readIds(kind: 'lette' | 'tolte', playerId: number): Set<string> {
  try {
    return new Set(JSON.parse(localStorage.getItem(key(kind, playerId)) ?? '[]') as string[])
  } catch {
    return new Set()
  }
}

function writeIds(kind: 'lette' | 'tolte', playerId: number, ids: Set<string>): void {
  try {
    localStorage.setItem(key(kind, playerId), JSON.stringify([...ids].slice(-300)))
  } catch {
    // Spazio pieno o disattivato: le notifiche tornano come prima, nessun danno
  }
}

/**
 * Le notifiche già lette su questo dispositivo, finché il backend non tiene lo stato.
 *
 * @param playerId Giocatore.
 * @returns Gli id letti.
 */
export const readSeen = (playerId: number) => readIds('lette', playerId)

/** Salva le notifiche lette. */
export const writeSeen = (playerId: number, ids: Set<string>) => writeIds('lette', playerId, ids)

/**
 * Le notifiche che il giocatore ha rimosso dal pannello (su questo dispositivo): l'evento resta
 * nelle sue pagine, sparisce solo dalla campanella.
 *
 * @param playerId Giocatore.
 * @returns Gli id rimossi.
 */
export const readRemoved = (playerId: number) => readIds('tolte', playerId)

/** Salva le notifiche rimosse. */
export const writeRemoved = (playerId: number, ids: Set<string>) => writeIds('tolte', playerId, ids)
