import { createContext, useContext, useEffect } from 'react'

export interface GuardValue {
  /** Una pagina dice se ha modifiche non salvate. */
  setDirty: (dirty: boolean) => void
  /** Va a un indirizzo, chiedendo prima se ci sono modifiche non salvate. */
  go: (to: string) => void
}

export const GuardContext = createContext<GuardValue | null>(null)

export function useGuard(): GuardValue {
  const guard = useContext(GuardContext)
  if (!guard) throw new Error('Va usato dentro <UnsavedGuardProvider>')
  return guard
}

/**
 * Una pagina con un modulo dice al backoffice se ha modifiche non salvate.
 *
 * @param dirty Vero con modifiche non salvate.
 * @returns `go(to)`: naviga chiedendo conferma se serve (per Annulla e simili).
 */
export function useUnsavedChanges(dirty: boolean): (to: string) => void {
  const { setDirty, go } = useGuard()
  useEffect(() => {
    setDirty(dirty)
    return () => setDirty(false)
  }, [dirty, setDirty])
  return go
}
