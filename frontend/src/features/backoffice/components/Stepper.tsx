import { Icon } from '@/components/ui/Icon'
import { Medallion } from '@/components/ui/Medallion'

/** Proprietà di {@link Stepper}. */
export interface StepperProps {
  label: string
  value: number
  onChange: (value: number) => void
  min?: number
  max?: number
}

/**
 * Contatore con meno e più nei medaglioni (tavola Backoffice-Pacchetti): per numeri piccoli, dove
 * un campo di testo sarebbe più lento. Il valore è annunciato ("Comuni: 3").
 */
export function Stepper({ label, value, onChange, min = 0, max = 20 }: StepperProps) {
  const button = (delta: -1 | 1) => {
    const next = value + delta
    const disabled = next < min || next > max
    return (
      <button
        type="button"
        onClick={() => onChange(next)}
        disabled={disabled}
        aria-label={`${delta < 0 ? 'Togli' : 'Aggiungi'}: ${label}`}
        className="cursor-pointer rounded-full border-0 bg-transparent p-0 disabled:cursor-default disabled:opacity-35"
      >
        <Medallion size={32}>
          <Icon name={delta < 0 ? 'rimuovi' : 'aggiungi'} size={14} className="text-gold-bright" />
        </Medallion>
      </button>
    )
  }
  return (
    <div className="flex flex-col gap-2">
      <span className="text-text-soft type-meta-strong">{label}</span>
      <span className="inline-flex h-11 w-fit items-center gap-3 rounded-control bg-field-bg px-1.5 inset-ring inset-ring-text/20">
        {button(-1)}
        <output
          aria-live="polite"
          aria-label={label}
          className="w-6 text-center text-text tabular-nums type-body-strong"
        >
          {value}
        </output>
        {button(1)}
      </span>
    </div>
  )
}
