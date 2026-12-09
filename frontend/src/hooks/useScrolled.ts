import { useEffect, useState } from 'react'

/**
 * Se la pagina è scorsa oltre una soglia: serve all'intestazione su telefono, trasparente in cima
 * e con fondo e filo d'oro appena il contenuto le passa sotto.
 *
 * @param threshold Pixel di scorrimento oltre i quali vale `true`.
 */
export function useScrolled(threshold = 8): boolean {
  const [scrolled, setScrolled] = useState(() => window.scrollY > threshold)
  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > threshold)
    onScroll()
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [threshold])
  return scrolled
}
