import { useAuth } from '@/features/auth/useAuth'
import { isJwtAdmin } from '@/lib/jwt'

/**
 * Il giocatore collegato è un amministratore? Si legge dal token, quindi vale anche dopo una
 * ricarica. Solo per mostrare il backoffice: i permessi veri li controlla il backend.
 *
 * @returns Vero per gli admin.
 */
export function useIsAdmin(): boolean {
  const { token } = useAuth()
  return token !== null && isJwtAdmin(token)
}
