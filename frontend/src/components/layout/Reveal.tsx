import { useEffect, useRef, useState, type ReactNode } from 'react'

/** Proprietà di {@link Reveal}. */
export interface RevealProps {
  children: ReactNode
  /** Ritardo in ms, per far comparire a scaglioni gli elementi di una fila. */
  delay?: number
  className?: string
  /** Elemento HTML (predefinito `div`; `li` dentro un elenco). */
  as?: 'div' | 'li'
}

/**
 * Comparsa allo scorrimento: il contenuto sale di poco e si accende la prima volta che entra nello
 * schermo, poi resta. Per le sezioni di una pagina lunga (landing), non per ciò che si vede subito.
 * Con "riduci movimento" o senza `IntersectionObserver` è visibile da subito.
 */
export function Reveal({ children, delay = 0, className = '', as: Tag = 'div' }: RevealProps) {
  const ref = useRef<HTMLElement>(null)
  const [shown, setShown] = useState(false)

  useEffect(() => {
    const el = ref.current
    if (!el || typeof IntersectionObserver === 'undefined') return
    const io = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          setShown(true)
          io.disconnect()
        }
      },
      { rootMargin: '0px 0px -10% 0px', threshold: 0.12 },
    )
    io.observe(el)
    return () => io.disconnect()
  }, [])

  return (
    <Tag
      ref={ref as never}
      style={{ transitionDelay: shown ? `${delay}ms` : '0ms' }}
      className={`transition-[opacity,translate] duration-700 ease-(--za-ease-out) motion-reduce:translate-y-0 motion-reduce:opacity-100 motion-reduce:transition-none ${shown ? 'translate-y-0 opacity-100' : 'translate-y-6 opacity-0'} ${className}`}
    >
      {children}
    </Tag>
  )
}
