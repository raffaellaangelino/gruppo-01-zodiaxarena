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

/**
 * Chiede il link per una password nuova: `POST /api/auth/password-reset`. Il backend risponde
 * sempre allo stesso modo, che l'email esista o no (non rivela chi è iscritto).
 *
 * @param email Email dell'account.
 * @throws {import('@/lib/http').ApiError} 400 se l'email non è valida, 0 se il server non risponde.
 */
export async function requestPasswordReset(email: string): Promise<void> {
  await request<void>('/auth/password-reset', { method: 'POST', body: { email }, token: null })
}

/**
 * Sceglie la password nuova con il link dell'email: `POST /api/auth/password-reset/confirm`.
 * Chiude tutte le sessioni dell'account: poi si accede con la password nuova.
 *
 * @param token Il token del link.
 * @param newPassword La password nuova.
 * @throws {import('@/lib/http').ApiError} 400 `RESET_TOKEN_INVALID` se il link è scaduto o già
 *   usato, 0 se il server non risponde.
 */
export async function confirmPasswordReset(token: string, newPassword: string): Promise<void> {
  await request<void>('/auth/password-reset/confirm', {
    method: 'POST',
    body: { token, newPassword },
    token: null,
  })
}

/**
 * Cambia la password: `PUT /api/account/password`. Gli altri dispositivi vengono disconnessi;
 * questo riceve una sessione nuova.
 *
 * @returns Il token nuovo di questa sessione.
 * @throws {import('@/lib/http').ApiError} 422 `WRONG_PASSWORD` se la password attuale è sbagliata.
 */
export async function changePassword(
  currentPassword: string,
  newPassword: string,
): Promise<string> {
  const { token } = await request<AuthResponse>('/account/password', {
    method: 'PUT',
    body: { currentPassword, newPassword },
  })
  return token
}

/**
 * Cambia l'email dell'account: `PUT /api/account/email`. Come per la password, gli altri
 * dispositivi vengono disconnessi e questo riceve una sessione nuova.
 *
 * @returns Il token nuovo di questa sessione.
 * @throws {import('@/lib/http').ApiError} 409 `EMAIL_TAKEN`, 422 `WRONG_PASSWORD`.
 */
export async function changeEmail(email: string, password: string): Promise<string> {
  const { token } = await request<AuthResponse>('/account/email', {
    method: 'PUT',
    body: { email, password },
  })
  return token
}
