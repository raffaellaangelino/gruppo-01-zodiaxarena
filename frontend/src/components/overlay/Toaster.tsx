import { useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { Link } from 'react-router'
import { TilePanel } from '@/components/panels/TilePanel'
import { ToastContext, type ToastInput } from '@/components/overlay/toast'
import { Icon, type IconName } from '@/components/ui/Icon'

/** Un avviso in pagina, con il suo numero. */
interface Toast extends ToastInput {
  id: number
  /** Sta uscendo: anima l'uscita, poi si toglie. */
  leaving?: boolean
}

/** Quanto resta un avviso, se non ci passi sopra o non ci entri con la tastiera. */
const DURATION_MS = 5500
/** Al massimo tre avvisi insieme: i più vecchi lasciano il posto. */
const MAX_TOASTS = 3
/** Uscita (`toast-out`, 260 ms) e chiusura dello spazio che lascia. */
const TOAST_OUT_MS = 460

/**
 * Avvisi a comparsa (FOUNDATIONS §4b: stanno sopra la pagina, quindi Riga in pannello pieno).
 * Su desktop in basso a destra, come le notifiche dei giochi per PC: lì non coprono mai la barra,
 * il titolo o l'azione principale della sezione (in alto a destra coprivano "Nuova sfida" subito
 * dopo averla lanciata). Su telefono e tablet in alto, sotto l'intestazione, perché in basso c'è la
 * barra delle sezioni. Restano anche cambiando pagina e spariscono da soli; si fermano
 * se ci passi sopra o ci entri con la tastiera, e si chiudono con la ×. Gli screen reader li
 * leggono senza spostare il fuoco.
 */
export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([])
  const nextId = useRef(1)

  // Chiudere non toglie subito: l'avviso esce scivolando, poi il suo spazio si richiude piano
  const dismiss = useCallback((id: number) => {
    setToasts((list) => list.map((t) => (t.id === id ? { ...t, leaving: true } : t)))
    window.setTimeout(() => setToasts((list) => list.filter((t) => t.id !== id)), TOAST_OUT_MS)
  }, [])
  const push = useCallback((toast: ToastInput) => {
    const id = nextId.current++
    setToasts((list) => {
      // Troppi insieme: il più vecchio ancora visibile lascia il posto, con la sua uscita
      const shown = list.filter((t) => !t.leaving)
      const oldest = shown.length >= MAX_TOASTS ? shown[0].id : null
      if (oldest !== null) {
        window.setTimeout(() => setToasts((l) => l.filter((t) => t.id !== oldest)), TOAST_OUT_MS)
      }
      return [...list.map((t) => (t.id === oldest ? { ...t, leaving: true } : t)), { ...toast, id }]
    })
  }, [])

  return (
    <ToastContext.Provider value={push}>
      {children}
      <section
        aria-label="Avvisi"
        aria-live="polite"
        className="pointer-events-none fixed top-[calc(3.5rem+env(safe-area-inset-top)+0.75rem)] right-3 left-3 z-70 flex flex-col items-stretch sm:left-auto sm:w-[24rem] xl:top-auto xl:right-6 xl:bottom-3"
      >
        {toasts.map((toast) => (
          <ToastItem key={toast.id} toast={toast} onDismiss={dismiss} />
        ))}
      </section>
    </ToastContext.Provider>
  )
}

const TONE_ICON: Record<NonNullable<ToastInput['tone']>, { icon: IconName; color: string }> = {
  success: { icon: 'conferma', color: 'text-success' },
  info: { icon: 'notifiche', color: 'text-gold-bright' },
}

function ToastItem({ toast, onDismiss }: { toast: Toast; onDismiss: (id: number) => void }) {
  const [paused, setPaused] = useState(false)
  const { id } = toast
  const onClose = useCallback(() => onDismiss(id), [onDismiss, id])
  const tone = TONE_ICON[toast.tone ?? 'success']

  useEffect(() => {
    if (paused || toast.leaving) return
    const timer = window.setTimeout(onClose, DURATION_MS)
    return () => window.clearTimeout(timer)
  }, [paused, onClose, toast.leaving])

  const pause = useMemo(
    () => ({
      onPointerEnter: () => setPaused(true),
      onPointerLeave: () => setPaused(false),
      onFocus: () => setPaused(true),
      onBlur: () => setPaused(false),
    }),
    [],
  )

  return (
    // Lo spazio dell'avviso si richiude (righe della griglia da 1fr a 0fr) dopo che è scivolato via
    <div
      className={`grid transition-[grid-template-rows,margin] duration-200 ease-(--za-ease-inout) ${toast.leaving ? 'mb-0 grid-rows-[0fr] delay-200' : 'mb-3 grid-rows-[1fr]'}`}
    >
      <div
        {...pause}
        className={`pointer-events-auto min-h-0 ${toast.leaving ? 'motion-safe:animate-toast-out' : 'motion-safe:animate-toast-in-m sm:motion-safe:animate-toast-in'}`}
      >
        <TilePanel solid as="div" variant="row" className="shadow-[0_1rem_2rem_rgba(0,0,0,0.45)]">
          <div className="flex items-start gap-3 py-3.5 pr-3 pl-5">
            <Icon
              name={toast.icon ?? tone.icon}
              size={20}
              className={`mt-0.5 shrink-0 ${toast.icon ? 'text-gold-bright' : tone.color}`}
            />
            <div className="flex min-w-0 flex-1 flex-col gap-1">
              <p className="text-text type-body-strong">{toast.title}</p>
              {toast.text && <p className="text-text-soft type-meta">{toast.text}</p>}
              {toast.action && (
                <Link
                  to={toast.action.to}
                  onClick={onClose}
                  className="hit-area relative self-start text-gold-bright no-underline type-meta-strong hover:underline"
                >
                  {toast.action.label} ›
                </Link>
              )}
            </div>
            <button
              type="button"
              onClick={onClose}
              aria-label="Chiudi l'avviso"
              className="flex size-8 shrink-0 cursor-pointer items-center justify-center rounded-full border-0 bg-transparent text-text-muted hover:bg-surface-2/60 hover:text-text"
            >
              <Icon name="chiudi" size={16} />
            </button>
          </div>
        </TilePanel>
      </div>
    </div>
  )
}
