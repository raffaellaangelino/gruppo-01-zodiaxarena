import { useEffect, useMemo, useRef } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useToast } from '@/components/overlay/toast'
import { challengesQuery } from '@/features/challenges/queries'
import { friendRequestsQuery } from '@/features/friends/queries'
import {
  isHandled,
  isOwnMatchReady,
  notificationSentence,
  toGameNotification,
  type GameNotification,
} from '@/features/notifications/feed'
import { notificationsQuery, useMarkNotificationsRead } from '@/features/notifications/queries'
import { tradesQuery } from '@/features/trades/queries'

/**
 * Margine tra l'arrivo di una notifica e la rilettura di una lista, prima di dire che la notifica
 * è superata: la lista deve essere stata riletta dopo, altrimenti una sfida appena arrivata
 * sembrerebbe già gestita.
 */
const LIST_AFTER_MS = 1_000

/**
 * Le notifiche che arrivano mentre giochi (una sfida, una proposta, una risposta, una richiesta
 * d'amicizia, una missione completata) compaiono anche come avviso a comparsa con la loro azione,
 * oltre che nella campanella. Solo quelle nuove e non lette: all'ingresso si prende nota di quelle
 * che ci sono già, senza avvisi.
 *
 * Segna anche come lette, da sola, le notifiche che non chiedono più nulla:
 * - "la partita è pronta" per chi l'ha appena accettata (il backend la manda a entrambi, ma chi
 *   ha accettato sta già guardando il Rotolo);
 * - "ti sfida", "ti propone uno scambio", "ti chiede l'amicizia" quando hai già risposto (anche
 *   da un altro dispositivo) o l'altro ha ritirato.
 *
 * Va montato una volta sola (nella shell); non disegna nulla.
 */
export function IncomingToasts() {
  const toast = useToast()
  const markRead = useMarkNotificationsRead()
  const notifications = useQuery(notificationsQuery)
  const items = useMemo(
    () =>
      (notifications.data ?? [])
        .map(toGameNotification)
        .filter((notification): notification is GameNotification => notification !== null),
    [notifications.data],
  )
  // Consulta le liste solo quando una notifica non letta può dipendere dal loro stato.
  const unreadTypes = new Set(
    items.filter((notification) => !notification.read).map(({ type }) => type),
  )
  const needsSentChallenges = unreadTypes.has('MATCH_READY')
  const sent = useQuery({ ...challengesQuery('SENT'), enabled: needsSentChallenges })
  const toPlay = useQuery({
    ...challengesQuery('TO_PLAY'),
    enabled: unreadTypes.has('CHALLENGE_RECEIVED'),
  })
  const trades = useQuery({
    ...tradesQuery('RECEIVED'),
    enabled: unreadTypes.has('TRADE_RECEIVED'),
  })
  const requests = useQuery({
    ...friendRequestsQuery('RECEIVED'),
    enabled: unreadTypes.has('FRIEND_REQUEST_RECEIVED'),
  })
  const known = useRef<Set<number> | null>(null)
  /** Quando il frontend ha visto ogni notifica la prima volta (orologio del browser). */
  const firstSeen = useRef(new Map<number, number>())
  const marked = useRef(new Set<number>())

  useEffect(() => {
    if (!notifications.isSuccess) return
    const now = Date.now()
    for (const n of items) if (!firstSeen.current.has(n.id)) firstSeen.current.set(n.id, now)

    // Da segnare come lette senza chiedere nulla al giocatore
    const sentIds = sent.isSuccess ? new Set(sent.data.map((c) => c.id)) : null
    const open = {
      challenges: new Set(
        (toPlay.data ?? []).filter((c) => c.status === 'PENDING').map((c) => c.id),
      ),
      trades: new Set((trades.data ?? []).filter((t) => t.status === 'PENDING').map((t) => t.id)),
      friendRequests: new Set((requests.data ?? []).map((r) => r.id)),
    }
    const listUpdatedAt: Record<string, number> = {
      CHALLENGE_RECEIVED: toPlay.isSuccess ? toPlay.dataUpdatedAt : 0,
      TRADE_RECEIVED: trades.isSuccess ? trades.dataUpdatedAt : 0,
      FRIEND_REQUEST_RECEIVED: requests.isSuccess ? requests.dataUpdatedAt : 0,
    }
    // Sfide a cui hai già risposto ma ancora nella lista (giocate, Rotolo da vedere): risposta certa
    const answered = new Set(
      (toPlay.data ?? []).filter((c) => c.status !== 'PENDING').map((c) => c.id),
    )
    const own = (n: GameNotification) => sentIds !== null && isOwnMatchReady(n, sentIds)
    const handled = (n: GameNotification) =>
      (n.type === 'CHALLENGE_RECEIVED' &&
        n.challengeId !== undefined &&
        answered.has(n.challengeId)) ||
      ((listUpdatedAt[n.type] ?? 0) > (firstSeen.current.get(n.id) ?? now) + LIST_AFTER_MS &&
        isHandled(n, open))
    const stale = items.filter(
      (n) => !n.read && !marked.current.has(n.id) && (own(n) || handled(n)),
    )
    if (stale.length > 0) {
      stale.forEach((n) => marked.current.add(n.id))
      markRead(stale.map((n) => n.id))
    }

    // Avvisi: solo le notifiche nuove, non lette e che chiedono attenzione
    if (needsSentChallenges && !sent.isSuccess) return
    if (known.current === null) {
      known.current = new Set(items.map((n) => n.id))
      return
    }
    for (const n of items) {
      if (known.current.has(n.id)) continue
      known.current.add(n.id)
      if (n.read || own(n)) continue
      toast({
        tone: n.type === 'MISSION_COMPLETED' ? 'success' : 'info',
        icon: n.icon,
        title: notificationSentence(n),
        action: n.action,
      })
    }
  }, [
    notifications.isSuccess,
    items,
    needsSentChallenges,
    sent.isSuccess,
    sent.data,
    toPlay.isSuccess,
    toPlay.data,
    toPlay.dataUpdatedAt,
    trades.isSuccess,
    trades.data,
    trades.dataUpdatedAt,
    requests.isSuccess,
    requests.data,
    requests.dataUpdatedAt,
    markRead,
    toast,
  ])

  return null
}
