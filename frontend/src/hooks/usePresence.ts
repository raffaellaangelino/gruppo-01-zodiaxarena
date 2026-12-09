import { useEffect, useState } from 'react'

/** Durata dell'uscita dei pannelli a comparsa (`--za-dur-fast`, animazione `pop-out`). */
export const POP_OUT_MS = 160

/**
 * Tiene un elemento in pagina il tempo della sua animazione di uscita: quando `open` diventa falso,
 * `mounted` resta vero ancora per `exitMs` e `closing` è vero, così l'elemento può sparire con
 * garbo invece di scomparire di colpo.
 *
 * @param open Se l'elemento deve essere aperto.
 * @param exitMs Durata dell'animazione di uscita.
 * @returns `mounted` (va disegnato) e `closing` (sta uscendo: usare l'animazione di uscita).
 */
export function usePresence(open: boolean, exitMs = POP_OUT_MS) {
  const [mounted, setMounted] = useState(open)
  // All'apertura si monta subito, durante il disegno (niente effetto in più)
  if (open && !mounted) setMounted(true)
  useEffect(() => {
    if (open || !mounted) return
    const timer = window.setTimeout(() => setMounted(false), exitMs)
    return () => window.clearTimeout(timer)
  }, [open, mounted, exitMs])
  return { mounted, closing: mounted && !open }
}
