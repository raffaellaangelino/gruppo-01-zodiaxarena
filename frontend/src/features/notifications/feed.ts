import { matchPath, PATHS, tradeProposalPath } from '@/app/paths'
import type { IconName } from '@/components/ui/Icon'
import type { Challenge } from '@/features/challenges/types'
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
 * @returns Le notifiche.
 */
export function notificationsFrom(
  toPlay: Challenge[],
  sent: Challenge[],
  received: Trade[],
  closed: Trade[],
): GameNotification[] {
  const list: GameNotification[] = []
  for (const c of toPlay) {
    const who = c.opponent.nickname
    if (c.status === 'PENDING' && c.direction === 'RECEIVED')
      list.push({
        id: `sfida-${c.id}`,
        icon: 'sfide',
        who,
        text: 'ti sfida. Accetta o rifiuta.',
        at: c.createdAt,
        action: { label: 'Gioca', to: PATHS.challenges },
      })
    if (c.status === 'PLAYED' && c.matchId !== null)
      list.push({
        id: `partita-${c.matchId}`,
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
        icon: 'sfide',
        who,
        text: 'ha rifiutato la sfida.',
        at: c.createdAt,
      })
    if (c.status === 'EXPIRED')
      list.push({
        id: `sfida-${c.id}-scaduta`,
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
    const base = { icon: 'scambi' as IconName, who, at: t.createdAt }
    if (t.status === 'COMPLETED')
      list.push({
        ...base,
        id: `scambio-${t.id}-ok`,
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
        text: 'lo scambio non è più valido: una carta non c’era più.',
      })
  }
  return list.sort((a, b) => parseApiDate(b.at) - parseApiDate(a.at)).slice(0, LIMIT)
}

/** Chiave delle notifiche lette, per giocatore (su questo dispositivo). */
const seenKey = (playerId: number) => `za.notifiche.lette.${playerId}`

/**
 * Le notifiche già lette su questo dispositivo, finché il backend non tiene lo stato.
 *
 * @param playerId Giocatore.
 * @returns Gli id letti.
 */
export function readSeen(playerId: number): Set<string> {
  try {
    return new Set(JSON.parse(localStorage.getItem(seenKey(playerId)) ?? '[]') as string[])
  } catch {
    return new Set()
  }
}

/**
 * Salva le notifiche lette.
 *
 * @param playerId Giocatore.
 * @param ids Gli id letti.
 */
export function writeSeen(playerId: number, ids: Set<string>): void {
  try {
    localStorage.setItem(seenKey(playerId), JSON.stringify([...ids].slice(-200)))
  } catch {
    // Spazio pieno o disattivato: le notifiche restano "nuove", nessun danno
  }
}
