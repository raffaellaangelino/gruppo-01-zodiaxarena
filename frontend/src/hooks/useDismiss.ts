import { useEffect, useRef, type RefObject } from 'react'

/**
 * Chiude un pannello a comparsa (menu, popover) con Esc o con un tocco fuori da `root`.
 * Con `returnFocus`, Esc riporta il fuoco sul pulsante che l'ha aperto. Attivo solo da aperto.
 */
export function useDismiss(
  open: boolean,
  root: RefObject<HTMLElement | null>,
  close: () => void,
  returnFocus?: RefObject<HTMLElement | null>,
) {
  // L'ultima `close` senza riagganciare gli ascoltatori a ogni disegno
  const onClose = useRef(close)
  useEffect(() => {
    onClose.current = close
  })

  useEffect(() => {
    if (!open) return
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== 'Escape') return
      onClose.current()
      returnFocus?.current?.focus()
    }
    const onDown = (e: PointerEvent) => {
      if (e.target instanceof Node && !root.current?.contains(e.target)) onClose.current()
    }
    document.addEventListener('keydown', onKey)
    document.addEventListener('pointerdown', onDown)
    return () => {
      document.removeEventListener('keydown', onKey)
      document.removeEventListener('pointerdown', onDown)
    }
  }, [open, root, returnFocus])
}
