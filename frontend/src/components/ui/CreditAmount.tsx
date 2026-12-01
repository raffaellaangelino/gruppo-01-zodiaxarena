import { Coin } from '@/components/ui/Coin'

/** Proprietà di {@link CreditAmount}. */
export interface CreditAmountProps {
  amount: number | string
  /**
   * `s`: barra e righe (moneta 20, numero 16). `m`: saldo e riepiloghi (moneta 28, numero 20).
   * `l`: prezzo del pacchetto (moneta 32, numero 32 in Cinzel).
   */
  size?: 's' | 'm' | 'l'
  /** Scrive "crediti" dopo il numero (predefinito sì). */
  label?: boolean
  /** Colore del numero: `default` testo, `gold` guadagno o prezzo, `muted` non disponibile (anche la moneta si spegne), `inherit` il colore di chi lo contiene. */
  tone?: 'default' | 'gold' | 'muted' | 'inherit'
  /** Segno davanti al numero (es. "+" per un guadagno). */
  sign?: string
  className?: string
}

const SIZES = {
  s: { coin: 20, em: 16, number: 'text-[1rem] font-bold', label: 'type-meta' },
  m: { coin: 28, em: 20, number: 'text-[1.25rem] font-extrabold', label: 'type-meta-strong' },
  l: { coin: 32, em: 32, number: 'font-display text-[2rem] font-bold', label: 'type-meta' },
} as const

const TONES = {
  default: 'text-text',
  gold: 'text-nav-ink-active',
  muted: 'text-text-muted',
  inherit: '',
}

/** Altezza delle cifre rispetto al corpo del carattere (Nunito e Cinzel, cifre maiuscole). */
const DIGIT_HEIGHT = 0.7
/** Etichetta "crediti": corpo 14 px; il suo centro visivo è a metà delle minuscole (0,25 em). */
const LABEL_CENTER = 14 * 0.25

/**
 * Una quantità di crediti: moneta, numero e "crediti", sempre allineati allo stesso modo: tutti e
 * tre centrati sullo stesso asse, il centro delle cifre (allineamento ottico). Centrare le scatole
 * non basta: con due caratteri diversi e corpi diversi i centri delle scatole non coincidono con
 * quelli che l'occhio vede. Le spaziature sono fisse per misura.
 */
export function CreditAmount({
  amount,
  size = 'm',
  label = true,
  tone = 'default',
  sign = '',
  className = '',
}: CreditAmountProps) {
  const s = SIZES[size]
  // La moneta poggia sulla linea di base del numero; poi scende di metà della sua altezza meno metà
  // delle cifre, così il suo centro coincide con il centro delle cifre (nell'allineamento alla linea
  // di base un margine negativo non conta: serve lo spostamento visivo).
  const drop = s.coin / 2 - (s.em * DIGIT_HEIGHT) / 2
  // L'etichetta, più piccola, sale finché il suo centro è sullo stesso asse
  const lift = (s.em * DIGIT_HEIGHT) / 2 - LABEL_CENTER
  return (
    <span
      className={`inline-flex items-baseline ${size === 's' ? 'gap-1.5' : 'gap-2'} ${className}`}
    >
      <span
        aria-hidden="true"
        className={`flex shrink-0 ${tone === 'muted' ? 'opacity-50 grayscale' : ''}`}
        style={{ transform: `translateY(${drop}px)` }}
      >
        <Coin size={s.coin} />
      </span>
      <b className={`leading-none tabular-nums ${s.number} ${TONES[tone]}`}>
        {sign}
        {amount}
      </b>
      {label && (
        <span
          className={`text-text-muted ${s.label}`}
          style={{ transform: `translateY(${-lift}px)` }}
        >
          crediti
        </span>
      )}
    </span>
  )
}
