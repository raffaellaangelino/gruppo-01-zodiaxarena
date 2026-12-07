import { Link } from 'react-router'
import { TilePanel } from '@/components/panels/TilePanel'
import type { Highlight } from '@/features/home/highlights'

/** Proprietà di {@link HighlightsTiles}. */
export interface HighlightsTilesProps {
  highlights: Highlight[]
}

/**
 * Tessere della Home mobile (FOUNDATIONS §6b-ter): stessa anatomia della Banda desktop
 * (visuale, categoria, titolo, una riga di stato), una Tessera in vetro per ciascuna. Su tablet
 * 2×2; su telefono (rev. 07/12) una fila che scorre di lato, con la terza che sporge, così la
 * Home sta in uno schermo come la base di un gioco.
 */
export function HighlightsTiles({ highlights }: HighlightsTilesProps) {
  return (
    <ul
      aria-label="Il tuo riepilogo"
      className="-mx-4 flex snap-x snap-mandatory scroll-px-4 [scrollbar-width:none] gap-3 overflow-x-auto overscroll-x-contain px-4 pt-1 pb-1 md:mx-0 md:grid md:grid-cols-2 md:overflow-visible md:px-0 [&::-webkit-scrollbar]:hidden"
    >
      {highlights.map((h) => (
        <li key={h.key} className="w-[42%] shrink-0 snap-start md:w-auto">
          <TilePanel as="div" className="h-full md:min-h-41">
            <Link
              to={h.to}
              aria-label={h.ariaLabel}
              className="flex h-full flex-col gap-1.5 px-4 pt-4 pb-3 text-text md:gap-2 md:px-5 md:pt-5 md:pb-4"
            >
              <span className="flex h-13 items-center pl-1 md:pl-2">{h.visual}</span>
              <span className="type-label text-gold">{h.category}</span>
              <span className="type-h3-compact">{h.title}</span>
              <span className="flex flex-wrap items-center gap-1 text-text-muted type-row-meta">
                {h.status}
              </span>
            </Link>
          </TilePanel>
        </li>
      ))}
    </ul>
  )
}
