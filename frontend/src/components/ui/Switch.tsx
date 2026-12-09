import type { ReactNode } from 'react'

/** Proprietà di {@link Switch}. */
export interface SwitchProps {
  checked: boolean
  onChange: (checked: boolean) => void
  /** Testo accanto all'interruttore: è anche il suo nome accessibile. */
  children: ReactNode
  className?: string
}

/**
 * Interruttore con il suo testo (tavole Collezione-Cielo e Scambi-Tavolo: "Mostra anche quelle
 * che non hai", "Doppioni prima"): oro quando è acceso. È un `switch` vero per gli screen reader.
 */
export function Switch({ checked, onChange, children, className = '' }: SwitchProps) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      onClick={() => onChange(!checked)}
      className={`hit-area relative flex h-9 shrink-0 cursor-pointer items-center gap-3 border-0 bg-transparent p-0 text-text type-meta-strong ${className}`}
    >
      <span
        aria-hidden="true"
        className={`relative h-6 w-10 shrink-0 rounded-full shadow-[inset_0_0_0_1px_rgba(243,235,221,0.2)] transition-colors ${
          checked ? 'bg-gold/80' : 'bg-surface-3'
        }`}
      >
        <span
          className={`absolute top-1 size-4 rounded-full bg-text-soft transition-[left] ${
            checked ? 'left-5' : 'left-1'
          }`}
        />
      </span>
      {children}
    </button>
  )
}
