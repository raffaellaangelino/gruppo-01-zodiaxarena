import type { ReactNode } from 'react'
import { TilePanel } from '@/components/panels/TilePanel'
import { LineTitle } from '@/components/ui/LineTitle'

/** Proprietà di {@link ScrollPanel}. */
export interface ScrollPanelProps {
  /** Titolo a linea, fermo in cima. */
  title: string
  /** Accanto al titolo (un filtro, "Tutti i conclusi ›"): resta fermo anche lui. */
  aside?: ReactNode
  /** Sopra la lista, fermo (es. un riepilogo o un campo di ricerca). */
  header?: ReactNode
  /** Le righe (`<li>`): sono loro a scorrere. */
  children: ReactNode
  className?: string
}

/**
 * Tessera con una lista che può crescere senza limite (scambi, storico, giocatori): alta quanto
 * il contenuto finché c'è spazio, poi si ferma al bordo dello schermo e scorre solo la lista,
 * con titolo e intestazione fermi. Così la pagina non scorre e non si perde il riferimento.
 * Va messa in una colonna flex con `min-h-0` (catena flex: niente altezze in percentuale).
 */
export function ScrollPanel({ title, aside, header, children, className = '' }: ScrollPanelProps) {
  return (
    <TilePanel
      aria-label={title}
      className={`tile-panel--scroll flex min-h-0 flex-[0_1_auto] flex-col ${className}`}
    >
      <div className="flex min-h-0 flex-1 flex-col px-6 pt-5 pb-2">
        {/* Il titolo a linea con stretch ha flex-1: in una colonna crescerebbe in altezza */}
        {/* Titolo su una riga: se accanto non c'è posto (telefono), ciò che sta a destra va sotto */}
        <div className="flex shrink-0 flex-wrap items-center gap-x-4 gap-y-1">
          <LineTitle stretch textClassName="type-panel-title whitespace-nowrap">
            {title}
          </LineTitle>
          {aside}
        </div>
        {header && <div className="shrink-0">{header}</div>}
        {/* La lista entra nei margini con un'imbottitura uguale: la barra di scorrimento sta verso
            la cornice, staccata dai pulsanti, e l'anello degli avatar non si taglia. Scorre dentro
            solo su desktop: su telefono scorre la pagina (una lista scorrevole dentro una pagina
            scorrevole intrappolava il dito) */}
        <ul className="mt-2 -mr-3 -ml-2 min-h-0 flex-1 pr-3 pl-2 xl:overflow-y-auto xl:overscroll-contain">
          {children}
        </ul>
      </div>
    </TilePanel>
  )
}
