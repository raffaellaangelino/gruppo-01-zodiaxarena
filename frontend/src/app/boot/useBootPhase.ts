import { useEffect, useState } from 'react'

/** Se i dati arrivano prima di così, la schermata di caricamento non compare affatto. */
const SHOW_AFTER_MS = 150

export type BootPhase = 'waiting' | 'loading' | 'ready'

/** Mostra l’attesa solo se necessaria e apre la pagina appena i dati sono pronti. */
export function useBootPhase(dataReady: boolean): BootPhase {
  const [showLoading, setShowLoading] = useState(false)

  useEffect(() => {
    if (dataReady) return
    const timer = window.setTimeout(() => setShowLoading(true), SHOW_AFTER_MS)
    return () => window.clearTimeout(timer)
  }, [dataReady])

  if (dataReady) return 'ready'
  return showLoading ? 'loading' : 'waiting'
}
