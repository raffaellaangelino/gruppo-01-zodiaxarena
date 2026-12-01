import { useEffect, useRef } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useToast } from '@/components/overlay/toast'
import { challengesQuery } from '@/features/challenges/queries'
import { notificationsFrom } from '@/features/notifications/feed'
import { friendRequestsQuery } from '@/features/friends/queries'
import { tradesQuery } from '@/features/trades/queries'

/**
 * Ciò che arriva mentre giochi (una sfida, una proposta di scambio, una richiesta d'amicizia, una
 * risposta) compare anche
 * come avviso a comparsa con la sua azione, oltre che nella campanella. Solo gli eventi nuovi e
 * fatti dall'altro giocatore: all'ingresso si prende nota di quelli che ci sono già, senza avvisi.
 * Va montato una volta sola (nella shell); non disegna nulla.
 */
export function IncomingToasts() {
  const toast = useToast()
  const toPlay = useQuery(challengesQuery('TO_PLAY'))
  const sent = useQuery(challengesQuery('SENT'))
  const received = useQuery(tradesQuery('RECEIVED'))
  const closed = useQuery(tradesQuery('CLOSED'))
  // Le richieste d'amicizia non bloccano gli altri avvisi se il loro endpoint non risponde
  const friendRequests = useQuery(friendRequestsQuery('RECEIVED'))
  const known = useRef<Set<string> | null>(null)
  const ready =
    toPlay.isSuccess &&
    sent.isSuccess &&
    received.isSuccess &&
    closed.isSuccess &&
    !friendRequests.isPending

  useEffect(() => {
    if (!ready) return
    const items = notificationsFrom(
      toPlay.data ?? [],
      sent.data ?? [],
      received.data ?? [],
      closed.data ?? [],
      friendRequests.data ?? [],
      // Tutte, senza taglio: se una sparisce, quella oltre il limite non deve sembrare nuova
      Infinity,
    )
    if (known.current === null) {
      known.current = new Set(items.map((n) => n.id))
      return
    }
    for (const n of items) {
      if (known.current.has(n.id)) continue
      known.current.add(n.id)
      if (!n.byOther) continue
      toast({
        tone: 'info',
        icon: n.icon,
        title: `${n.who} ${n.text}`,
        action: n.action,
      })
    }
  }, [ready, toPlay.data, sent.data, received.data, closed.data, friendRequests.data, toast])

  return null
}
