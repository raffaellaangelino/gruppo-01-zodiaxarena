/*
 * Elenco di scelte del pattern W3C "select-only combobox": il <select> nativo è proprio ciò che
 * qui non si vuole (apre il menu del sistema operativo), quindi listbox e option sono div con i
 * ruoli ARIA; il fuoco resta sull'elenco e la voce attiva si indica con aria-activedescendant,
 * per questo le voci non sono focalizzabili e la tastiera la gestisce l'elenco.
 */
/* oxlint-disable jsx-a11y/prefer-tag-over-role, jsx-a11y/click-events-have-key-events, jsx-a11y/interactive-supports-focus */
import {
  useEffect,
  useId,
  useLayoutEffect,
  useRef,
  useState,
  type CSSProperties,
  type KeyboardEvent,
} from 'react'
import { createPortal } from 'react-dom'
import { TilePanel } from '@/components/panels/TilePanel'
import { Icon } from '@/components/ui/Icon'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { usePresence } from '@/hooks/usePresence'

/** Una scelta del selettore. */
export interface SelectOption {
  value: string
  label: string
}

/** Proprietà di {@link SelectField}. */
export interface SelectFieldProps {
  /** Nome del campo; sempre presente per gli screen reader, anche se nascosto. */
  label: string
  /** Nasconde l'etichetta quando il nome è già scritto sopra un gruppo (es. "Data di nascita"). */
  hideLabel?: boolean
  /** Testo mostrato finché non si sceglie (es. "Giorno"). */
  placeholder: string
  options: SelectOption[]
  value: string
  onValueChange: (value: string) => void
  /** Campo non valido: bordo rosso. Il messaggio lo scrive il gruppo sotto i campi. */
  invalid?: boolean
  disabled?: boolean
  /** Suggerimento di compilazione del browser (vale sulla ruota del telefono). */
  autoComplete?: string
  /**
   * `field` (base): campo dei moduli, etichetta sopra, alto 44. `filter`: filtro di una lista
   * (tavola Collezione-Cielo, "Ordina: ATK"): pillola alta 36 con il nome dentro e la scelta in oro.
   */
  variant?: 'field' | 'filter'
  id?: string
  className?: string
}

/**
 * Selettore del design system. Con il mouse apre un elenco nostro agganciato al campo (in un
 * livello sopra la pagina, così nessun pannello che scorre lo taglia; verso l'alto se sotto non c'è
 * posto) (pannello pieno
 * con la Riga, voce scelta in oro con il segno): mai il menu del sistema operativo, che ha un altro
 * aspetto per ogni computer. Si usa anche da tastiera (frecce, Home/Fine, Invio, Esc, la lettera
 * iniziale) e gli screen reader lo leggono come un elenco di scelte. Al tocco resta il `<select>`
 * nativo: sul telefono apre la ruota del sistema, la più comoda con il pollice.
 */
export function SelectField(props: SelectFieldProps) {
  const touch = useMediaQuery('(pointer: coarse)')
  return touch ? <NativeSelect {...props} /> : <ListSelect {...props} />
}

/** Classi della cornice del campo, uguali nelle due versioni. */
function frame(variant: 'field' | 'filter', invalid: boolean) {
  if (variant === 'filter') {
    return 'hit-area relative flex h-9 shrink-0 items-center gap-1 rounded-pill pr-9 pl-4 inset-ring inset-ring-field-border focus-within:inset-ring-2 focus-within:inset-ring-field-border-focus hover:inset-ring-field-border-focus'
  }
  const ring = invalid
    ? 'inset-ring-2 inset-ring-field-border-error'
    : 'inset-ring inset-ring-field-border focus-within:inset-ring-2 focus-within:inset-ring-field-border-focus hover:inset-ring-field-border-focus'
  return `relative flex h-11 items-center rounded-control bg-field-bg ${ring}`
}

function ListSelect({
  label,
  hideLabel = false,
  placeholder,
  options,
  value,
  onValueChange,
  invalid = false,
  disabled = false,
  variant = 'field',
  id,
  className = '',
}: SelectFieldProps) {
  const generatedId = useId()
  const buttonId = id ?? generatedId
  const labelId = `${buttonId}-etichetta`
  const listId = `${buttonId}-elenco`
  const [open, setOpen] = useState(false)
  const pop = usePresence(open)
  const [active, setActive] = useState(0)
  const root = useRef<HTMLDivElement>(null)
  const button = useRef<HTMLButtonElement>(null)
  const list = useRef<HTMLDivElement>(null)
  const popup = useRef<HTMLDivElement>(null)
  // Dove si apre l'elenco: sopra la pagina, agganciato al campo (verso l'alto se sotto non c'è posto)
  const [place, setPlace] = useState<{
    style: CSSProperties
    up: boolean
    /** Dentro una finestra modale l'elenco sta nella finestra: il resto della pagina è inerte. */
    host: Element
  } | null>(null)
  const chosenIndex = options.findIndex((o) => o.value === value)
  const chosen = chosenIndex >= 0 ? options[chosenIndex].label : null

  const openList = () => {
    const r = button.current?.getBoundingClientRect()
    if (r) {
      const height = Math.min(288, options.length * 36 + 24)
      const below = window.innerHeight - r.bottom
      const up = below < height + 16 && r.top > below
      setPlace({
        up,
        host: root.current?.closest('dialog') ?? document.body,
        style: {
          position: 'fixed',
          inset: 'auto',
          left: r.left,
          minWidth: r.width,
          zIndex: 90,
          ...(up ? { bottom: window.innerHeight - r.top + 8 } : { top: r.bottom + 8 }),
        },
      })
    }
    setActive(Math.max(chosenIndex, 0))
    setOpen(true)
  }
  const close = (refocus = true) => {
    setOpen(false)
    if (refocus) button.current?.focus()
  }
  const choose = (index: number) => {
    const option = options[index]
    if (option && option.value !== value) onValueChange(option.value)
    close()
  }

  // Aperto: il fuoco va sull'elenco e la voce scelta si vede; un clic fuori lo chiude
  useEffect(() => {
    if (!open) return
    list.current?.focus({ preventScroll: true })
    const onDown = (e: PointerEvent) => {
      const t = e.target as Node
      if (!root.current?.contains(t) && !popup.current?.contains(t)) setOpen(false)
    }
    // L'elenco è agganciato al campo: se sotto scorre qualcosa o la finestra cambia, si chiude
    const onMove = (e: Event) => {
      if (!popup.current?.contains(e.target as Node)) setOpen(false)
    }
    const onResize = () => setOpen(false)
    document.addEventListener('pointerdown', onDown)
    document.addEventListener('scroll', onMove, true)
    window.addEventListener('resize', onResize)
    return () => {
      document.removeEventListener('pointerdown', onDown)
      document.removeEventListener('scroll', onMove, true)
      window.removeEventListener('resize', onResize)
    }
  }, [open])

  // L'elenco è un popover: sta nel livello più alto, sopra la pagina e sopra le finestre modali,
  // e si posiziona rispetto allo schermo anche dentro una finestra
  useLayoutEffect(() => {
    const el = popup.current
    if (pop.mounted && el && !el.matches(':popover-open')) el.showPopover()
  }, [pop.mounted, place])

  useEffect(() => {
    if (!open) return
    list.current
      ?.querySelector<HTMLElement>(`[data-index="${active}"]`)
      ?.scrollIntoView({ block: 'nearest' })
  }, [open, active])

  const onButtonKey = (e: KeyboardEvent) => {
    if (['ArrowDown', 'ArrowUp', 'Enter', ' '].includes(e.key)) {
      e.preventDefault()
      openList()
    }
  }

  const onListKey = (e: KeyboardEvent) => {
    const last = options.length - 1
    const moves: Record<string, number> = {
      ArrowDown: Math.min(active + 1, last),
      ArrowUp: Math.max(active - 1, 0),
      Home: 0,
      End: last,
      PageDown: Math.min(active + 8, last),
      PageUp: Math.max(active - 8, 0),
    }
    if (e.key in moves) {
      e.preventDefault()
      setActive(moves[e.key])
    } else if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault()
      choose(active)
    } else if (e.key === 'Escape') {
      e.preventDefault()
      close()
    } else if (e.key === 'Tab') {
      close(false)
    } else if (e.key.length === 1) {
      // La lettera iniziale porta alla prima voce che comincia così, dopo quella attiva
      const letter = e.key.toLowerCase()
      const order = [...options.slice(active + 1), ...options.slice(0, active + 1)]
      const hit = order.find((o) => o.label.toLowerCase().startsWith(letter))
      if (hit) setActive(options.indexOf(hit))
    }
  }

  const filter = variant === 'filter'
  return (
    <div
      ref={root}
      className={filter ? `relative shrink-0 ${className}` : `flex flex-col gap-2 ${className}`}
    >
      {!filter && (
        <span id={labelId} className={hideLabel ? 'sr-only' : 'text-text-soft type-meta-strong'}>
          {label}
        </span>
      )}
      <div className={`${frame(variant, invalid)} ${disabled ? 'opacity-45' : ''}`}>
        <button
          ref={button}
          id={buttonId}
          type="button"
          disabled={disabled}
          aria-haspopup="listbox"
          aria-expanded={open}
          aria-controls={open ? listId : undefined}
          aria-labelledby={filter ? undefined : `${labelId} ${buttonId}`}
          aria-label={filter ? `${label}: ${chosen ?? placeholder}` : undefined}
          onClick={() => (open ? close() : openList())}
          onKeyDown={onButtonKey}
          className={`absolute inset-0 size-full cursor-pointer border-0 bg-transparent outline-none disabled:cursor-default ${filter ? 'rounded-pill' : 'rounded-control'}`}
        >
          {/* Il valore scelto fa parte del nome del pulsante ("Mese, agosto") */}
          {!filter && <span className="sr-only">{chosen ?? placeholder}</span>}
        </button>
        {filter ? (
          <span aria-hidden="true" className="pointer-events-none flex items-center gap-1">
            <span className="text-text type-meta-strong">{label}:</span>
            <span className="text-gold-bright type-meta-strong">{chosen ?? placeholder}</span>
          </span>
        ) : (
          <span
            aria-hidden="true"
            className={`pointer-events-none truncate pr-10 pl-4 type-body ${chosen ? 'text-text' : 'text-text-muted'}`}
          >
            {chosen ?? placeholder}
          </span>
        )}
        <Icon
          name="espandi"
          size={filter ? 14 : 16}
          className={`pointer-events-none absolute text-text-muted transition-transform ${filter ? 'right-3.5' : 'right-4'} ${open ? 'rotate-180' : ''}`}
        />
      </div>

      {pop.mounted &&
        place &&
        createPortal(
          <div
            ref={popup}
            popover="manual"
            style={place.style}
            className={`m-0 overflow-visible border-0 bg-transparent p-0 ${filter ? 'w-max' : ''}`}
          >
            <TilePanel
              solid
              as="div"
              variant="row"
              className={`tile-panel--scroll flex max-h-72 min-w-full flex-col shadow-[0_1rem_2rem_rgba(0,0,0,0.45)] ${place.up ? 'origin-bottom-left' : 'origin-top-left'} ${pop.closing ? 'pointer-events-none motion-safe:animate-pop-out' : 'motion-safe:animate-pop-in'}`}
            >
              <div
                ref={list}
                id={listId}
                role="listbox"
                tabIndex={-1}
                aria-label={label}
                aria-activedescendant={`${listId}-${active}`}
                onKeyDown={onListKey}
                className="flex min-h-0 flex-1 flex-col overflow-y-auto overscroll-contain p-2 outline-none"
              >
                {options.map((option, index) => {
                  const selected = option.value === value
                  return (
                    <div
                      key={option.value}
                      id={`${listId}-${index}`}
                      data-index={index}
                      role="option"
                      aria-selected={selected}
                      onPointerMove={() => setActive(index)}
                      onClick={() => choose(index)}
                      className={`flex min-h-9 cursor-pointer items-center gap-2 rounded-thumb pr-4 pl-2 whitespace-nowrap type-meta-strong ${index === active ? 'bg-surface-3/70' : ''} ${selected ? 'text-gold-bright' : 'text-text'}`}
                    >
                      <span aria-hidden="true" className="flex w-4 shrink-0 justify-center">
                        {selected && <Icon name="conferma" size={14} />}
                      </span>
                      {option.label}
                    </div>
                  )
                })}
              </div>
            </TilePanel>
          </div>,
          place.host,
        )}
    </div>
  )
}

/** Al tocco: il `<select>` nativo, che sul telefono apre la ruota del sistema. */
function NativeSelect({
  label,
  hideLabel = false,
  placeholder,
  options,
  value,
  onValueChange,
  invalid = false,
  disabled = false,
  autoComplete,
  variant = 'field',
  id,
  className = '',
}: SelectFieldProps) {
  const generatedId = useId()
  const selectId = id ?? generatedId

  if (variant === 'filter') {
    // Tutta la pillola apre la ruota: il <select> invisibile la copre per intero
    const chosen = options.find((option) => option.value === value)?.label ?? placeholder
    return (
      <div className={`${frame('filter', false)} ${className}`}>
        <label htmlFor={selectId} className="text-text type-meta-strong">
          {label}:
        </label>
        <span aria-hidden="true" className="text-gold-bright type-meta-strong">
          {chosen}
        </span>
        <Icon
          name="espandi"
          size={14}
          className="pointer-events-none absolute right-3.5 text-text-muted"
        />
        <select
          id={selectId}
          value={value}
          disabled={disabled}
          onChange={(e) => onValueChange(e.target.value)}
          className="absolute inset-x-0 -inset-y-1 h-[calc(100%+0.5rem)] w-full cursor-pointer appearance-none rounded-pill opacity-0"
        >
          {options.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      </div>
    )
  }

  return (
    <div className={`flex flex-col gap-2 ${className}`}>
      <label
        htmlFor={selectId}
        className={hideLabel ? 'sr-only' : 'text-text-soft type-meta-strong'}
      >
        {label}
      </label>
      <div className={frame('field', invalid)}>
        <select
          id={selectId}
          value={value}
          disabled={disabled}
          autoComplete={autoComplete}
          aria-invalid={invalid || undefined}
          onChange={(e) => onValueChange(e.target.value)}
          className={`h-full w-full cursor-pointer appearance-none bg-transparent pr-10 pl-4 shadow-none outline-none type-body ${value === '' ? 'text-text-muted' : 'text-text'}`}
        >
          <option value="" disabled>
            {placeholder}
          </option>
          {options.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
        <Icon
          name="espandi"
          size={16}
          className="pointer-events-none absolute right-4 text-text-muted"
        />
      </div>
    </div>
  )
}
