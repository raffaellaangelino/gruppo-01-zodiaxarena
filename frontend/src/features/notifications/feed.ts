import { matchPath, PATHS, tradeProposalPath } from '@/app/paths'
import type { IconName } from '@/components/ui/Icon'
import type { NotificationDto } from '@/features/notifications/api'

/** Una notifica pronta per la campanella e per gli avvisi. */
export interface GameNotification {
  /** Id del backend: serve a segnarla come letta. */
  id: number
  type: NotificationDto['type']
  read: boolean
  icon: IconName
  /** Testo prima del nome, se la frase non comincia con il giocatore. */
  before?: string
  /** Il giocatore coinvolto, in grassetto; assente nelle notifiche del sistema. */
  who?: string
  /** Il resto della frase. */
  text: string
  /** Data e ora dell'evento. */
  at: string
  action?: { label: string; to: string }
  /** La sfida, lo scambio o la richiesta d'amicizia a cui si riferisce. */
  challengeId?: number
  tradeId?: number
  friendshipId?: number
}

/**
 * Traduce una notifica del backend nelle frasi della tavola Notifiche, con l'azione che serve. Un
 * tipo che il frontend non conosce ancora non si mostra (`null`): meglio niente che una frase vaga.
 *
 * @param dto La notifica del backend.
 * @returns La notifica da mostrare, o `null`.
 */
export function toGameNotification(dto: NotificationDto): GameNotification | null {
  const who = dto.actor?.nickname
  const { challengeId, matchId, tradeId, friendshipId } = dto.ref
  const base = {
    id: dto.id,
    type: dto.type,
    read: dto.read,
    at: dto.createdAt,
    who,
    challengeId,
    tradeId,
    friendshipId,
  }
  switch (dto.type) {
    case 'CHALLENGE_RECEIVED':
      return {
        ...base,
        icon: 'sfide',
        text: 'ti sfida. Accetta o rifiuta.',
        action: { label: 'Gioca', to: PATHS.challenges },
      }
    case 'MATCH_READY':
      return {
        ...base,
        icon: 'rotolo',
        before: 'La partita con ',
        text: ' è pronta: il Rotolo ti aspetta.',
        action: matchId !== undefined ? { label: 'Guarda', to: matchPath(matchId) } : undefined,
      }
    case 'CHALLENGE_DECLINED':
      return { ...base, icon: 'sfide', text: 'ha rifiutato la sfida.' }
    case 'CHALLENGE_CANCELLED':
      return { ...base, icon: 'sfide', text: 'ha ritirato la sfida.' }
    case 'CHALLENGE_EXPIRED':
      return who
        ? { ...base, icon: 'scadenza', text: 'non ha risposto: la sfida è scaduta.' }
        : { ...base, icon: 'scadenza', text: 'Una sfida è scaduta senza risposta.' }
    case 'TRADE_RECEIVED':
      return {
        ...base,
        icon: 'scambi',
        text: 'ti propone uno scambio.',
        action:
          tradeId !== undefined ? { label: 'Rispondi', to: tradeProposalPath(tradeId) } : undefined,
      }
    case 'TRADE_ACCEPTED':
      return {
        ...base,
        icon: 'scambi',
        text: 'ha accettato il tuo scambio.',
        action: { label: 'Collezione', to: PATHS.collection },
      }
    case 'TRADE_DECLINED':
      return { ...base, icon: 'scambi', text: 'ha rifiutato il tuo scambio.' }
    case 'TRADE_WITHDRAWN':
      return { ...base, icon: 'scambi', text: 'ha ritirato la sua proposta.' }
    case 'TRADE_INVALID':
      return {
        ...base,
        icon: 'scambi',
        before: 'Lo scambio con ',
        text: ' non è più valido: una carta non c’era più.',
      }
    case 'FRIEND_REQUEST_RECEIVED':
      return {
        ...base,
        icon: 'gruppo',
        text: 'ti chiede l’amicizia.',
        action: { label: 'Rispondi', to: PATHS.friends },
      }
    case 'FRIEND_REQUEST_ACCEPTED':
      return {
        ...base,
        icon: 'gruppo',
        before: 'Tu e ',
        text: ' ora siete amici.',
        action: { label: 'Amici', to: PATHS.friends },
      }
    case 'MISSION_COMPLETED':
      return {
        ...base,
        icon: 'crediti',
        who: undefined,
        text: 'Missione completata: i crediti sono già nel tuo saldo.',
        action: { label: 'Missioni', to: PATHS.missions },
      }
    case 'FACTION_WINDOW_OPEN':
      return {
        ...base,
        icon: 'luna-piena',
        who: undefined,
        text: 'È luna piena: puoi cambiare Fazione.',
        action: { label: 'Fazione', to: PATHS.faction },
      }
    case 'SUN_GUARANTEED_NEXT':
      return {
        ...base,
        icon: 'sole',
        who: undefined,
        text: 'Il Sole è garantito nella prossima Stella che apri.',
        action: { label: 'Negozio', to: PATHS.shop },
      }
    default:
      return null
  }
}

/** La frase intera, senza grassetto: per gli avvisi e per i lettori di schermo. */
export function notificationSentence(n: GameNotification): string {
  if (!n.who) return n.text
  return n.before ? `${n.before}${n.who}${n.text}` : `${n.who} ${n.text}`
}

/**
 * Una partita pronta per una sfida che non hai inviato tu: l'hai accettata tu, quindi la stai già
 * guardando. Il backend la notifica a entrambi; per chi ha accettato non è una novità.
 *
 * @param n La notifica.
 * @param sentChallengeIds Gli id di tutte le sfide inviate dal giocatore.
 * @returns Vero se la notifica è il seguito di una tua azione.
 */
export function isOwnMatchReady(n: GameNotification, sentChallengeIds: Set<number>): boolean {
  return (
    n.type === 'MATCH_READY' && n.challengeId !== undefined && !sentChallengeIds.has(n.challengeId)
  )
}

/** Ciò che aspetta ancora una tua risposta: sfide, proposte di scambio, richieste d'amicizia. */
export interface OpenItems {
  challenges: Set<number>
  trades: Set<number>
  friendRequests: Set<number>
}

/**
 * Una notifica che chiedeva una risposta ("ti sfida", "ti propone", "ti chiede l'amicizia") a cui
 * hai già risposto, qui o su un altro dispositivo, o che nel frattempo è stata ritirata: non ha
 * più niente da farti fare.
 *
 * @param n La notifica.
 * @param open Ciò che aspetta ancora una risposta.
 * @returns Vero se la notifica è superata.
 */
export function isHandled(n: GameNotification, open: OpenItems): boolean {
  switch (n.type) {
    case 'CHALLENGE_RECEIVED':
      return n.challengeId !== undefined && !open.challenges.has(n.challengeId)
    case 'TRADE_RECEIVED':
      return n.tradeId !== undefined && !open.trades.has(n.tradeId)
    case 'FRIEND_REQUEST_RECEIVED':
      return n.friendshipId !== undefined && !open.friendRequests.has(n.friendshipId)
    default:
      return false
  }
}

/** Per quanti giorni una notifica resta nel pannello: oltre, sparisce da sola. */
export const KEEP_DAYS = 7

/** Le notifiche tolte dal pannello, ricordate su questo dispositivo (il backend non le cancella). */
const removedKey = (playerId: number) => `za.notifiche.rimosse.${playerId}`

/**
 * Le notifiche che il giocatore ha rimosso dal pannello su questo dispositivo: l'evento resta
 * nelle sue pagine, sparisce solo dalla campanella.
 *
 * @param playerId Giocatore.
 * @returns Gli id rimossi.
 */
export function readRemoved(playerId: number): Set<number> {
  try {
    return new Set(JSON.parse(localStorage.getItem(removedKey(playerId)) ?? '[]') as number[])
  } catch {
    return new Set()
  }
}

/** Salva le notifiche rimosse. */
export function writeRemoved(playerId: number, ids: Set<number>): void {
  try {
    localStorage.setItem(removedKey(playerId), JSON.stringify([...ids].slice(-300)))
  } catch {
    // Spazio pieno o disattivato: le notifiche tornano come prima, nessun danno
  }
}
