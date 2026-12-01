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

/** Uno stream che non è fallito entro questo tempo si considera aperto (vedi `run`). */
const OPEN_AFTER_MS = 1_500

/**
 * Pausa tra l'evento e il ricaricamento. Il backend manda l'evento prima di aver salvato
 * (contratto API §13.3): chiedendo subito si rischia di leggere i dati di prima. Raccoglie
 * anche più eventi vicini in un solo ricaricamento.
 */
const SETTLE_MS = 400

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
