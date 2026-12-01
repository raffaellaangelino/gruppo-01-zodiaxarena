import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router'
import { PATHS } from '@/app/paths'
import { useToast } from '@/components/overlay/toast'
import { ApiError } from '@/lib/http'
import type { PlayerRef } from '@/domain/game'
import { createChallenge } from '@/features/challenges/api'
import { NEW_CHALLENGE_COPY } from '@/features/challenges/messages'
import { refreshChallenges } from '@/features/challenges/queries'

/** Perché il lancio non è riuscito. */
export type CreateChallengeFailure =
  'alreadyPending' | 'deckInvalid' | 'notFound' | 'network' | 'server'

/**
 * Traduce l'errore del lancio nel motivo da mostrare.
 *
 * @param error Errore lanciato da `createChallenge`.
 * @returns Il motivo.
 */
function toFailure(error: unknown): CreateChallengeFailure {
  if (!(error instanceof ApiError)) return 'server'
  if (error.isNetworkError) return 'network'
  if (error.code === 'CHALLENGE_ALREADY_PENDING') return 'alreadyPending'
  if (error.code === 'DECK_INVALID' || error.status === 422) return 'deckInvalid'
  if (error.status === 404) return 'notFound'
  return 'server'
}

/**
 * Lancia una sfida. Se va bene, riscarica le liste e porta alla scheda Inviate, dove la sfida
 * compare "In attesa", con un avviso di conferma.
 *
 * @returns La funzione per lanciare, lo stato dell'invio e il motivo di un errore.
 */
export function useCreateChallenge() {
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  const toast = useToast()
  const mutation = useMutation({
    mutationFn: ({ opponent, deckId }: { opponent: PlayerRef; deckId: number }) =>
      createChallenge(opponent.id, deckId),
    onSuccess: async (_id, { opponent }) => {
      await refreshChallenges(queryClient)
      toast({
        title: NEW_CHALLENGE_COPY.launched(opponent.nickname),
        text: NEW_CHALLENGE_COPY.launchedText,
      })
      void navigate(PATHS.challengesSent, { replace: true })
    },
  })
  return {
    launch: mutation.mutate,
    launching: mutation.isPending,
    failure: mutation.error ? toFailure(mutation.error) : null,
    reset: mutation.reset,
  }
}
