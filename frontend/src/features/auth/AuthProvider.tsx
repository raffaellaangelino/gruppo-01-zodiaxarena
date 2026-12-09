import { useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { setSessionRefresher, setUnauthorizedHandler } from '@/lib/http'
import { getJwtExpiry, getJwtSubject } from '@/lib/jwt'
import { loginRequest, logoutRequest } from '@/features/auth/api'
import { AuthContext, type AuthContextValue } from '@/features/auth/AuthContext'
import {
  clearToken,
  onTokenChangedElsewhere,
  readToken,
  saveToken,
} from '@/features/auth/tokenStorage'
import { REFRESH_MARGIN_MS, refreshSession } from '@/features/auth/session'
import type { LoginCredentials } from '@/features/auth/types'

/** Ritardo massimo di `setTimeout` (circa 24 giorni): oltre, il timer scatterebbe subito. */
const MAX_TIMEOUT_MS = 2 ** 31 - 1

/** Proprietà di {@link AuthProvider}. */
export interface AuthProviderProps {
  children: ReactNode
}

/**
 * Gestisce la sessione del giocatore per tutta l'applicazione.
 *
 * - All'avvio riprende il token salvato, anche se è scaduto: la sessione vive nel cookie di
 *   rinnovo (7 giorni) e il primo rinnovo la rimette in piedi.
 * - Rinnova il token (dura 15 minuti) un minuto prima che scada; se una richiesta riceve 401 lo
 *   rinnova e la ripete (`lib/http`). Chiude la sessione solo se il rinnovo viene rifiutato.
 * - Uscendo revoca la sessione sul server e svuota la cache dei dati del server.
 * - Resta allineato alle altre schede: un rinnovo altrove passa il token nuovo senza perdere i
 *   dati; un'uscita o un altro account altrove sì.
 *
 * Va dentro `QueryClientProvider`.
 */
export function AuthProvider({ children }: AuthProviderProps) {
  const [token, setToken] = useState<string | null>(readToken)
  const queryClient = useQueryClient()

  /** Chiude la sessione nel browser (il server l'ha già rifiutata, o l'ha chiusa un'altra scheda). */
  const endSession = useCallback(() => {
    clearToken()
    setToken(null)
    queryClient.clear() // i dati del giocatore non restano in memoria per chi accede dopo
  }, [queryClient])

  /** "Esci": revoca la sessione sul server, poi la chiude qui. */
  const logout = useCallback(() => {
    void logoutRequest()
    endSession()
  }, [endSession])

  const startSession = useCallback(
    (newToken: string) => {
      // Ogni cache usa chiavi globali. Un nuovo account deve partire da dati vuoti,
      // altrimenti il profilo, le carte, i crediti e i mazzi del precedente restano visibili.
      queryClient.clear()
      saveToken(newToken)
      setToken(newToken)
    },
    [queryClient],
  )

  const replaceToken = useCallback((newToken: string) => {
    saveToken(newToken)
    setToken(newToken)
  }, [])

  const login = useCallback(
    async (credentials: LoginCredentials) => startSession(await loginRequest(credentials)),
    [startSession],
  )

  // Il client HTTP rinnova qui dopo un 401, e avvisa qui se il rinnovo non riesce.
  useEffect(() => {
    setSessionRefresher(async (expired) => {
      const renewed = await refreshSession(expired)
      if (renewed) setToken(renewed)
      return renewed
    })
    setUnauthorizedHandler(endSession)
    return () => {
      setSessionRefresher(null)
      setUnauthorizedHandler(null)
    }
  }, [endSession])

  // Rinnovo un minuto prima della scadenza (subito, se il token salvato è già scaduto).
  useEffect(() => {
    if (!token) return
    const expiry = getJwtExpiry(token)
    if (expiry === null) return
    const delay = expiry - REFRESH_MARGIN_MS - Date.now()
    if (delay > MAX_TIMEOUT_MS) return
    const timer = window.setTimeout(
      () => {
        refreshSession(token).then(
          (renewed) => (renewed ? setToken(renewed) : endSession()),
          // Server spento: la sessione resta; ci riprova la prossima richiesta che riceve 401
          () => undefined,
        )
      },
      Math.max(0, delay),
    )
    return () => window.clearTimeout(timer)
  }, [token, endSession])

  // Accesso, rinnovo o uscita in un'altra scheda.
  useEffect(
    () =>
      onTokenChangedElsewhere((newToken) => {
        // Stesso giocatore (un rinnovo): solo il token nuovo. Uscita o altro account: dati via.
        const sameAccount =
          newToken !== null && token !== null && getJwtSubject(newToken) === getJwtSubject(token)
        if (!sameAccount) queryClient.clear()
        setToken(newToken)
      }),
    [queryClient, token],
  )

  const value = useMemo<AuthContextValue>(
    () => ({ token, isAuthenticated: token !== null, login, startSession, replaceToken, logout }),
    [token, login, startSession, replaceToken, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
