import { Icon } from '@/components/ui/Icon'
import type { FilterChip } from '@/features/collection/album'
import { COLLECTION_COPY } from '@/features/collection/messages'
import { useHideOnScroll } from '@/hooks/useHideOnScroll'

const COPY = COLLECTION_COPY.filters

/**
 * Barra dei filtri della Collezione su telefono (rev. 07/12, richiesta dell'utente: «piccola,
 * compatta, fissa»). Una riga sola, ferma sotto l'intestazione: "Filtri" con il numero di quelli
 * attivi (apre il foglio), i filtri attivi come gettoni da togliere con un tocco (scorrono di lato)
 * e, se ci sono, i doppioni da riciclare. Scorrendo le carte verso il basso si nasconde, appena si
 * torna su ricompare.
 */
export function CollectionMobileBar({
  chips,
  onOpen,
  onRemove,
  summary,
  duplicates,
  onRecycle,
}: {
  chips: FilterChip[]
  onOpen: () => void
  onRemove: (chip: FilterChip) => void
  /** Senza filtri: cosa si sta guardando ("Tutte le carte"); con filtri: quante ne passano. */
  summary: string
  duplicates: { copies: number; recycleValue: number }
  onRecycle: () => void
}) {
  const hidden = useHideOnScroll()
  return (
    <div
      className={`backdrop-blur-sm sticky top-(--shell-top) z-20 -mx-4 border-b border-line-soft bg-bg-deep/90 px-4 py-2 transition-transform duration-(--za-dur-base) ease-(--za-ease-out) motion-reduce:transition-none ${
        hidden ? '-translate-y-[calc(100%+var(--shell-top))]' : ''
      }`}
    >
      <div className="flex h-11 items-center gap-2">
        <button
          type="button"
          onClick={onOpen}
          aria-label={COPY.openWith(chips.length)}
          className={`flex h-11 shrink-0 cursor-pointer items-center gap-2 rounded-pill border-0 px-4 font-display text-[0.8125rem] font-bold tracking-[0.1em] uppercase ${
            chips.length > 0
              ? 'bg-gold-bright/15 text-gold-bright shadow-[inset_0_0_0_1px_var(--za-gold)]'
              : 'bg-surface-2/70 text-gold-bright shadow-[inset_0_0_0_1px_rgba(217,185,124,0.4)]'
          }`}
        >
          <Icon name="filtri" size={16} />
          {COPY.open}
          {chips.length > 0 && (
            <span
              aria-hidden="true"
              className="font-sans tracking-normal flex size-5 items-center justify-center rounded-full bg-gold-bright text-[0.6875rem] text-text-on-gold"
            >
              {chips.length}
            </span>
          )}
        </button>

        {chips.length > 0 ? (
          <ul className="-my-2 flex min-w-0 flex-1 [scrollbar-width:none] gap-2 overflow-x-auto py-2 [&::-webkit-scrollbar]:hidden">
            {chips.map((chip) => (
              <li key={chip.key} className="shrink-0">
                <button
                  type="button"
                  onClick={() => onRemove(chip)}
                  aria-label={COPY.remove(chip.label)}
                  className="hit-area relative flex h-8 cursor-pointer items-center gap-1.5 rounded-pill border-0 bg-surface-2 px-3 whitespace-nowrap text-text shadow-[inset_0_0_0_1px_var(--za-gold)] type-meta-strong"
                >
                  {chip.label}
                  <Icon name="chiudi" size={14} className="text-text-muted" />
                </button>
              </li>
            ))}
          </ul>
        ) : (
          <span className="min-w-0 flex-1 truncate text-text-muted type-meta">{summary}</span>
        )}

        {duplicates.copies > 0 && (
          <button
            type="button"
            onClick={onRecycle}
            aria-label={COLLECTION_COPY.filters.recycle(duplicates.copies, duplicates.recycleValue)}
            className="relative flex size-11 shrink-0 cursor-pointer items-center justify-center rounded-full border-0 bg-transparent text-gold-bright inset-ring inset-ring-gold/50"
          >
            <Icon name="ricicla" size={18} />
            <span
              aria-hidden="true"
              className="absolute -top-1 -right-1 flex h-5 min-w-5 items-center justify-center rounded-full bg-gold-bright px-1 text-[0.6875rem] font-bold text-text-on-gold"
            >
              {duplicates.copies}
            </span>
          </button>
        )}
      </div>
      {chips.length > 0 && (
        <p className="mt-1 text-text-muted type-caption" aria-live="polite">
          {summary}
        </p>
      )}
    </div>
  )
}
