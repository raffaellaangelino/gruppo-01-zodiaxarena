import { useEffect, useState } from 'react'

/**
 * Nasconde una barra mentre la pagina scorre verso il basso e la rimostra appena si torna su (lo
 * schema delle app: più spazio per il contenuto, i comandi a un gesto di distanza). In cima alla
 * pagina la barra si vede sempre.
 *
 * @param enabled Se falso la barra resta sempre visibile (es. su desktop).
 * @param threshold Pixel di scorrimento sotto i quali non si nasconde mai.
 * @returns `true` quando la barra va nascosta.
 */
export function useHideOnScroll(enabled = true, threshold = 120): boolean {
  const [hidden, setHidden] = useState(false)

  useEffect(() => {
    if (!enabled) return
    let last = window.scrollY
    let frame = 0
    const onScroll = () => {
      cancelAnimationFrame(frame)
      frame = requestAnimationFrame(() => {
        const y = window.scrollY
        const delta = y - last
        // Piccoli movimenti (il dito che trema) non cambiano niente
        if (Math.abs(delta) < 6) return
        setHidden(delta > 0 && y > threshold)
        last = y
      })
    }
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => {
      window.removeEventListener('scroll', onScroll)
      cancelAnimationFrame(frame)
    }
  }, [enabled, threshold])

  return enabled && hidden
}
