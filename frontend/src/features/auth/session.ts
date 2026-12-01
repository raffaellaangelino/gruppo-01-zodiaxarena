import { refreshRequest } from '@/features/auth/api'
import { readToken, saveToken } from '@/features/auth/tokenStorage'
import { ApiError } from '@/lib/http'
import { isJwtValid } from '@/lib/jwt'

/** Un token che scade entro questo margine si considera già da rinnovare. */
export const REFRESH_MARGIN_MS = 60_000

/** Nome del blocco condiviso tra le schede dello stesso browser. */
const LOCK = 'za.auth.refresh'

let inFlight: Promise<string | null> | null = null

/** Esegue `task` tenendo il blocco tra le schede, dove il browser lo permette. */
function withLock<T>(task: () => Promise<T>): Promise<T> {
  return typeof navigator !== 'undefined' && navigator.locks
    ? navigator.locks.request(LOCK, task)
    : task()
}

/**
 * Rinnova la sessione una volta sola anche se lo chiedono più richieste o più schede insieme. Il
 * backend ruota il cookie di rinnovo e, se uno già usato torna indietro, chiude tutte le sessioni
 * del giocatore: per questo il rinnovo passa per un blocco condiviso e, se intanto un'altra scheda
 * ha già un token nuovo, si usa quello senza chiamare il server.
 *
 * @param current Il token che si vuole sostituire (scaduto o in scadenza).
 * @returns Il token nuovo, oppure `null` se la sessione è finita (rinnovo rifiutato).
 * @throws {ApiError} Con stato 0 se il server non risponde: la sessione resta aperta.
 */
export function refreshSession(current: string | null): Promise<string | null> {
  inFlight ??= withLock(async () => {
    const saved = readToken()
    if (saved && saved !== current && isJwtValid(saved, Date.now() + REFRESH_MARGIN_MS)) {
      return saved
    }
    try {
      const token = await refreshRequest()
      saveToken(token)
      return token
    } catch (error) {
      if (error instanceof ApiError && error.isNetworkError) throw error
      return null
    }
  }).finally(() => {
    inFlight = null
  })
  return inFlight
}
