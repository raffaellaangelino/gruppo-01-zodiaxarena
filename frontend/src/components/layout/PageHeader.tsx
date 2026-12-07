import type { ReactNode } from 'react'

/** Proprietà di {@link PageHeader}. */
export interface PageHeaderProps {
  title: string
  /** Le schede della sezione (`PageTabs`), accanto al titolo. */
  tabs?: ReactNode
  /** A destra: l'azione della sezione o un dato (es. "Nuova sfida", il saldo). */
  aside?: ReactNode
  /** Sotto il titolo, a tutta larghezza: una riga che spiega la pagina. */
  children?: ReactNode
  className?: string
}

/**
 * Testata delle pagine di gioco: titolo, schede e azione a destra. È la stessa in tutte le
 * pagine, così il titolo sta sempre allo stesso punto: la riga è alta quanto un pulsante (44 px)
 * e il titolo vi poggia in basso, qualunque cosa ci sia a destra. Va subito sotto la barra, dentro
 * il `main` con `pt-(--shell-top)`.
 */
export function PageHeader({ title, tabs, aside, children, className = '' }: PageHeaderProps) {
  return (
    <header
      className={`flex shrink-0 flex-wrap items-center justify-between gap-x-10 gap-y-4 pt-6 xl:pt-8 ${className}`}
    >
      {/* Telefono: titolo e schede sempre su due righe. Su una riga ci stavano solo con il carattere di
          riserva: arrivato il Cinzel, più largo, le schede andavano a capo e la pagina saltava (CLS) */}
      <div className="flex flex-wrap items-end gap-x-10 gap-y-2 max-sm:flex-col max-sm:items-start sm:min-h-11">
        <h1 className="text-text type-h1-m xl:type-h1">{title}</h1>
        {tabs}
      </div>
      {aside}
      {children && <div className="-mt-2 basis-full">{children}</div>}
    </header>
  )
}
