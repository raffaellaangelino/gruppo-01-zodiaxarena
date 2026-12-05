/** Senza eventi in tempo reale, le liste (sfide, scambi, amici, contatori) si riguardano così spesso. */
const POLL_MS = 30_000

/**
 * Con lo stream aperto basta un controllo di sicurezza, per un evento perso (lo stream tiene gli
 * eventi solo in memoria, contratto API §13.3). Ogni 2 minuti costa poco e copre i casi rari.
 */
const SAFETY_MS = 120_000

let live = false

/**
 * Segna se lo stream degli eventi è aperto (lo fa `LiveEvents`).
 *
 * @param open Vero mentre lo stream è aperto o si sta aprendo.
 */
export function setLive(open: boolean): void {
  live = open
}

/**
 * Ogni quanto riscaricare una lista che cambia per mano di altri giocatori: da usare come
 * `refetchInterval` delle richieste. Si rilegge a ogni aggiornamento della richiesta.
 *
 * @returns I millisecondi tra un controllo e l'altro.
 */
export function pollInterval(): number {
  return live ? SAFETY_MS : POLL_MS
}
