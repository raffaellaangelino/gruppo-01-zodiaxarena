import {
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
  type MouseEvent,
  type ReactNode,
} from 'react'
import { Link, useNavigate, type LinkProps } from 'react-router'
import { Dialog } from '@/components/overlay/Dialog'
import { GoldButton } from '@/components/ui/GoldButton'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import { GuardContext, useGuard } from '@/features/backoffice/components/unsavedGuardContext'
import { BACKOFFICE_COPY } from '@/features/backoffice/messages'

const COPY = BACKOFFICE_COPY.guard

/**
 * Protezione delle modifiche non salvate nel backoffice. L'app usa `BrowserRouter`, dove il blocco
 * della navigazione di React Router non c'è: qui si proteggono i collegamenti del backoffice (menu,
 * percorso, «Torna al gioco», Annulla di una pagina nuova) con una conferma, e la chiusura o
 * ricarica della scheda con quella del browser. Il tasto «indietro» del browser resta scoperto.
 */
export function UnsavedGuardProvider({ children }: { children: ReactNode }) {
  const navigate = useNavigate()
  const dirtyRef = useRef(false)
  const [dirty, setDirtyState] = useState(false)
  const [pending, setPending] = useState<string | null>(null)

  const setDirty = useCallback((value: boolean) => {
    dirtyRef.current = value
    setDirtyState(value)
  }, [])

  useEffect(() => {
    if (!dirty) return
    const onBeforeUnload = (event: BeforeUnloadEvent) => event.preventDefault()
    window.addEventListener('beforeunload', onBeforeUnload)
    return () => window.removeEventListener('beforeunload', onBeforeUnload)
  }, [dirty])

  const go = useCallback(
    (to: string) => {
      if (dirtyRef.current) setPending(to)
      else navigate(to)
    },
    [navigate],
  )

  const value = useMemo(() => ({ setDirty, go }), [setDirty, go])

  return (
    <GuardContext value={value}>
      {children}
      {pending !== null && (
        <Dialog label={COPY.title} onClose={() => setPending(null)} className="max-w-[30rem]">
          <div className="flex flex-col gap-4 px-6 pt-8 pb-6 md:px-8">
            <h2 className="pr-12 type-h2-m text-text md:type-h2">{COPY.title}</h2>
            <p className="text-text-soft type-body">{COPY.text}</p>
            <div className="flex flex-wrap items-center justify-end gap-3">
              <TertiaryButton
                tone="risk"
                onClick={() => {
                  const to = pending
                  setPending(null)
                  setDirty(false)
                  navigate(to)
                }}
              >
                {COPY.leave}
              </TertiaryButton>
              <GoldButton onClick={() => setPending(null)} className="w-40">
                {COPY.stay}
              </GoldButton>
            </div>
          </div>
        </Dialog>
      )}
    </GuardContext>
  )
}

/** Collegamento del backoffice che chiede conferma se la pagina ha modifiche non salvate. */
export function GuardedLink({ to, onClick, ...props }: LinkProps & { to: string }) {
  const { go } = useGuard()
  return (
    <Link
      to={to}
      {...props}
      onClick={(event: MouseEvent<HTMLAnchorElement>) => {
        onClick?.(event)
        if (event.defaultPrevented || event.metaKey || event.ctrlKey || event.shiftKey) return
        event.preventDefault()
        go(to)
      }}
    />
  )
}
