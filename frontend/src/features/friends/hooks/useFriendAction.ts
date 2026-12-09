import { useMutation, useQueryClient } from '@tanstack/react-query'
import {
  acceptFriendRequest,
  declineFriendRequest,
  removeFriend,
  sendFriendRequest,
  withdrawFriendRequest,
} from '@/features/friends/api'
import { refreshFriends } from '@/features/friends/queries'
import { ApiError } from '@/lib/http'

/** Le azioni sugli amici. `target` è l'id della richiesta, o del giocatore per `add` e `remove`. */
export type FriendAction = 'add' | 'accept' | 'decline' | 'withdraw' | 'remove'

const ACTIONS: Record<FriendAction, (target: number) => Promise<void>> = {
  add: sendFriendRequest,
  accept: acceptFriendRequest,
  decline: declineFriendRequest,
  withdraw: withdrawFriendRequest,
  remove: removeFriend,
}

/** Perché non è riuscita: qualcosa è cambiato nel frattempo (409/404), o rete e server. */
export type FriendActionFailure = 'changed' | 'failed'

/**
 * Un'azione sugli amici; a ogni esito riscarica amici e richieste. Un 409 o un 404 vogliono dire
 * che l'altro ha già agito (ha ritirato, ha accettato, vi siete già aggiunti): non è un guasto,
 * le liste si aggiornano e la pagina lo dice.
 *
 * @returns `run(action, target)`, quale azione è in corso e su cosa, e l'ultimo esito negativo.
 */
export function useFriendAction() {
  const queryClient = useQueryClient()
  const mutation = useMutation({
    mutationFn: ({ action, target }: { action: FriendAction; target: number }) =>
      ACTIONS[action](target),
    onSettled: () => refreshFriends(queryClient),
  })
  const error = mutation.error
  const failure: FriendActionFailure | null = !error
    ? null
    : error instanceof ApiError && (error.status === 409 || error.status === 404)
      ? 'changed'
      : 'failed'
  return {
    run: mutation.mutateAsync,
    /** L'azione in corso, per disattivare solo i suoi pulsanti. */
    pending: mutation.isPending ? (mutation.variables ?? null) : null,
    failure,
    /** Su cosa non è riuscita l'ultima azione. */
    failed: failure ? (mutation.variables ?? null) : null,
    reset: mutation.reset,
  }
}
