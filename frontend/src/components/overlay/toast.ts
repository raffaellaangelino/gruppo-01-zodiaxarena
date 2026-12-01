import { createContext, useContext } from 'react'
import type { IconName } from '@/components/ui/Icon'

/** Un avviso a comparsa. */
export interface ToastInput {
  /** `success`: un'azione è andata a buon fine. `info`: è successo qualcosa (una sfida in arrivo). */
  tone?: 'success' | 'info'
  /** La frase principale, breve. */
  title: string
  /** Una seconda riga facoltativa (cosa cambia, cosa fare). */
  text?: string
  /** Icona al posto di quella del tono (es. `sfide` per una sfida in arrivo). */
  icon?: IconName
  /** Un'azione: porta dove serve e chiude l'avviso. */
  action?: { label: string; to: string }
}

/** Il canale degli avvisi: lo fornisce {@link ToastProvider} (`components/overlay/Toaster`). */
export const ToastContext = createContext<((toast: ToastInput) => void) | null>(null)

/**
 * Mostra un avviso a comparsa: `const toast = useToast(); toast({ title: 'Proposta inviata' })`.
 * Per gli esiti delle azioni e per ciò che arriva mentre giochi. Gli errori di un modulo restano
 * accanto al campo (`FormAlert`), dove servono.
 */
export function useToast() {
  const push = useContext(ToastContext)
  if (!push) throw new Error('useToast va usato dentro <ToastProvider>')
  return push
}
