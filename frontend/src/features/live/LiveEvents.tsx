import { useQueryClient } from '@tanstack/react-query'
import { useEffect } from 'react'
import { readEventStream } from '@/lib/eventStream'
import { ApiError, openStream } from '@/lib/http'
import { ALL_REFRESHERS, EVENTS_PATH, REFRESHERS, type Refresher } from '@/features/live/events'
import { setLive } from '@/features/live/liveStatus'

/** Attese prima di riaprire lo stream caduto: sempre più lunghe, fino a 30 secondi. */
const RETRY_MS = [1_000, 2_000, 5_000, 10_000, 30_000]

/** Uno stream rimasto aperto almeno così a lungo era sano: il prossimo tentativo riparte da 1 s. */
const HEALTHY_MS = 60_000

/**
 * Uno stream che non è fallito entro questo tempo si considera aperto (vedi `run`). Il backend
 * ora risponde subito con `READY`; l'attesa resta come rete di sicurezza.
 */
const OPEN_AFTER_MS = 1_500

/**
 * Pausa tra l'evento e il ricaricamento: raccoglie più eventi vicini (per esempio una partita
 * che cambia sfide, missioni e notifiche insieme) in un solo ricaricamento. Il backend manda
 * gli eventi dopo il salvataggio, tranne `MATCH_FAILED` (contratto API §13.3).
 */
const SETTLE_MS = 400

/** Motivo di `SESSION_REVOKED` quando questa sessione è uscita (logout da un'altra scheda). */
const LOGOUT_REASON = 'LOGOUT'

/** Il motivo di `SESSION_REVOKED`, oppure `null` se il contenuto non si legge. */
function revokeReason(data: string): string | null {
  try {
    const reason: unknown = (JSON.parse(data) as { reason?: unknown }).reason
    return typeof reason === 'string' ? reason : null
  } catch {
    return null
  }
}

/** Attende, salvo annullamento. */
function wait(ms: number, signal: AbortSignal): Promise<void> {
  return new Promise((resolve) => {
    const timer = window.setTimeout(resolve, ms)
    signal.addEventListener('abort', () => {
      window.clearTimeout(timer)
      resolve()
    })
  })
}

/**
 * Tiene aperto lo stream degli eventi del giocatore (sfide, scambi, richieste d'amicizia) e,
 * a ogni evento, riscarica solo le liste coinvolte: avvisi, contatori e pagine si aggiornano
 * subito, senza riguardare tutto ogni 30 secondi. Se lo stream cade lo riapre da solo e
 * riscarica quello che si è perso; intanto torna il controllo ogni 30 secondi (`liveStatus`).
 *
 * Dopo `SESSION_REVOKED` con motivo `LOGOUT` (questa sessione è uscita, per esempio da un'altra
 * scheda) lo stream non si riapre: l'evento fa già una richiesta che, con la sessione chiusa,
 * riporta all'accesso. Con gli altri motivi (cambio di password o di email) si riapre come
 * sempre: se la sessione di questa scheda è ancora valida, lo stream riparte.
 *
 * Non disegna nulla. Va nel guscio delle pagine interne, con `key` sull'account: un altro
 * account apre il suo stream.
 */
export function LiveEvents() {
  const queryClient = useQueryClient()

  useEffect(() => {
    const controller = new AbortController()
    const { signal } = controller
    const due = new Set<Refresher>()
    let settleTimer: number | undefined

    const schedule = (refreshers: Iterable<Refresher>) => {
      for (const refresher of refreshers) due.add(refresher)
      window.clearTimeout(settleTimer)
      settleTimer = window.setTimeout(() => {
        const batch = [...due]
        due.clear()
        batch.forEach((refresh) => void refresh(queryClient))
      }, SETTLE_MS)
    }

    const run = async () => {
      let attempt = 0
      let dropped = false
      let loggedOut = false
      while (!signal.aborted) {
        const openedAt = Date.now()
        setLive(true)
        try {
          const opening = openStream(EVENTS_PATH, signal)
          if (dropped) {
            // Riaperto dopo una caduta: gli eventi di mezzo sono persi, si riscarica tutto. Il
            // backend risponde solo al primo evento, quindi non si aspetta la risposta: se la
            // richiesta non è fallita entro poco, lo stream è aperto.
            const failed = await Promise.race([
              opening.then(
                () => false,
                () => true,
              ),
              wait(OPEN_AFTER_MS, signal).then(() => false),
            ])
            if (!failed && !signal.aborted) schedule(ALL_REFRESHERS)
          }
          const response = await opening
          await readEventStream(response, (event) => {
            attempt = 0
            if (event.name === 'SESSION_REVOKED' && revokeReason(event.data) === LOGOUT_REASON) {
              loggedOut = true
            }
            const refresh = REFRESHERS[event.name]
            if (refresh) schedule([refresh])
          })
        } catch (error) {
          if (signal.aborted) return
          // Sessione finita (il client HTTP l'ha già chiusa) o stream che non esiste: si smette
          if (error instanceof ApiError && error.status >= 400 && error.status < 500) {
            setLive(false)
            return
          }
        }
        if (signal.aborted) return
        setLive(false)
        if (loggedOut) return
        dropped = true
        if (Date.now() - openedAt >= HEALTHY_MS) attempt = 0
        await wait(RETRY_MS[Math.min(attempt, RETRY_MS.length - 1)], signal)
        attempt += 1
      }
    }

    void run()
    return () => {
      controller.abort()
      window.clearTimeout(settleTimer)
      setLive(false)
    }
  }, [queryClient])

  return null
}
