import { request } from '@/lib/http'
import type { AuthResponse, LoginCredentials } from '@/features/auth/types'

/**
 * Accesso con email e password.
 *
 * @param credentials Email e password.
 * @param signal Per annullare la richiesta.
 * @returns Il token JWT.
 * @throws {import('@/lib/http').ApiError} 401 se le credenziali sono errate, 0 se il server non risponde.
 */
export async function loginRequest(
  credentials: LoginCredentials,
  signal?: AbortSignal,
): Promise<string> {
  const { token } = await request<AuthResponse>('/auth/login', {
    method: 'POST',
    body: credentials,
    token: null,
    signal,
  })
  return token
}

/**
 * Rinnova la sessione: `POST /api/auth/refresh`. Il backend legge il cookie `za_refresh` (lo manda
 * il browser da solo), lo sostituisce con uno nuovo e restituisce un access token nuovo.
 *
 * @returns Il token JWT nuovo.
 * @throws {import('@/lib/http').ApiError} 401 se la sessione è scaduta o revocata, 0 se il server
 *   non risponde.
 */
export async function refreshRequest(): Promise<string> {
  const { token } = await request<AuthResponse>('/auth/refresh', { method: 'POST', token: null })
  return token
}

/**
 * Chiude la sessione sul server: `POST /api/auth/logout` revoca il cookie `za_refresh`. Non
 * fallisce mai: se il server non risponde, l'uscita nel browser avviene lo stesso.
 */
export async function logoutRequest(): Promise<void> {
  await request<void>('/auth/logout', { method: 'POST', token: null }).catch(() => undefined)
}
