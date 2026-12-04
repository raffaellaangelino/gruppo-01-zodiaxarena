import { queryOptions, useMutation, useQueryClient, type QueryClient } from '@tanstack/react-query'
import { pollInterval } from '@/features/live/liveStatus'
import {
  fetchNotifications,
  markNotificationsRead,
  type NotificationDto,
} from '@/features/notifications/api'

/** Chiave delle notifiche. */
export const NOTIFICATIONS_KEY = ['notifications'] as const

/** Richiesta delle notifiche: le aggiorna l'evento `NOTIFICATION_CREATED` (`features/live`). */
export const notificationsQuery = queryOptions({
  queryKey: NOTIFICATIONS_KEY,
  queryFn: ({ signal }) => fetchNotifications(signal),
  // Con gli eventi in tempo reale basta un controllo di sicurezza (`liveStatus`)
  refetchInterval: pollInterval,
})

/**
 * Riscarica le notifiche.
 *
 * @param queryClient Cache delle richieste.
 */
export function refreshNotifications(queryClient: QueryClient): Promise<void> {
  return queryClient.invalidateQueries({ queryKey: NOTIFICATIONS_KEY })
}

/**
 * Segna come lette alcune notifiche o tutte. La campanella si spegne subito; se il server non
 * risponde, alla rilettura tornano come erano.
 *
 * @returns La funzione da chiamare con gli id, oppure `'all'`.
 */
export function useMarkNotificationsRead(): (target: number[] | 'all') => void {
  const queryClient = useQueryClient()
  const { mutate } = useMutation({
    mutationFn: markNotificationsRead,
    onMutate: async (target) => {
      await queryClient.cancelQueries({ queryKey: NOTIFICATIONS_KEY })
      queryClient.setQueryData<NotificationDto[]>(NOTIFICATIONS_KEY, (list) =>
        list?.map((n) => (target === 'all' || target.includes(n.id) ? { ...n, read: true } : n)),
      )
    },
    onSettled: () => refreshNotifications(queryClient),
  })
  return mutate
}
