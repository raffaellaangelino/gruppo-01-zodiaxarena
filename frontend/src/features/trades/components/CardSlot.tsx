/**
 * Posto vuoto per una carta (tavole Scambi-Vuota e Scambi-Tavolo): cornice tratteggiata con il
 * rombo al centro, nelle proporzioni della carta (5:7). Decorativo.
 *
 * @param width Larghezza in px; con `fluid` riempie la colonna della griglia.
 */
export function CardSlot({ width = 132, fluid = false }: { width?: number; fluid?: boolean }) {
  return (
    <span
      aria-hidden="true"
      style={fluid ? undefined : { width }}
      className={`flex aspect-[5/7] shrink-0 items-center justify-center rounded-(--za-card-radius) bg-bg-deep/40 inset-ring inset-ring-line-soft ${fluid ? 'w-full' : ''}`}
    >
      <span className="size-2 rotate-45 border border-gold/50" />
    </span>
  )
}
