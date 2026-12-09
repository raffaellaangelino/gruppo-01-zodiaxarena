import { ElementEmblem } from '@/components/game/ElementEmblem'
import { TIER_COLOR } from '@/components/game/tierStyle'
import { Dialog } from '@/components/overlay/Dialog'
import { GoldButton } from '@/components/ui/GoldButton'
import { Switch } from '@/components/ui/Switch'
import { ELEMENT_LABELS, SIGN_GLYPHS, SIGN_LABELS, TIER_LABELS } from '@/domain/labels'
import {
  ELEMENT_ORDER,
  NO_FILTERS,
  SIGN_ORDER,
  STATE_LABELS,
  TIER_ORDER,
  type CollectionFilters,
  type EntryState,
} from '@/features/collection/album'
import { toggle } from '@/features/collection/filterStyle'
import { COLLECTION_COPY } from '@/features/collection/messages'
import type { ReactNode } from 'react'

const COPY = COLLECTION_COPY.filters

/** Scelta accesa o spenta nel foglio: lo stesso trattamento per stati, segni e rarità. */
const CHOICE = (on: boolean) =>
  `cursor-pointer border-0 transition-shadow ${
    on
      ? 'bg-gold-bright/15 text-gold-bright shadow-[inset_0_0_0_1px_var(--za-gold)]'
      : 'bg-surface-2/60 text-text-soft'
  }`

/**
 * Tutti i filtri della Collezione su telefono (rev. 07/12, richiesta dell'utente): un foglio dal
 * basso aperto dalla barra compatta. Elemento, rarità, segno, stato e "Solo possedute", con le
 * etichette per esteso (sul telefono c'è lo spazio in altezza, non in larghezza). I filtri valgono
 * subito; in fondo, fermi, "Azzera" e "Mostra N carte", che chiude il foglio sul risultato.
 */
export function CollectionFilterSheet({
  filters,
  onChange,
  resultCount,
  onClose,
}: {
  filters: CollectionFilters
  onChange: (filters: CollectionFilters) => void
  resultCount: number
  onClose: () => void
}) {
  return (
    <Dialog sheet label={COPY.open} onClose={onClose} className="max-w-[36rem]">
      <div className="flex flex-col gap-5 px-5 pt-6">
        <h2 className="pr-14 type-h3 tracking-[0.08em] text-text uppercase">{COPY.open}</h2>

        <Group title={COPY.element}>
          <div className="grid grid-cols-4 gap-2">
            {ELEMENT_ORDER.map((el) => {
              const on = filters.elements.includes(el)
              return (
                <button
                  key={el}
                  type="button"
                  aria-pressed={on}
                  onClick={() => onChange({ ...filters, elements: toggle(filters.elements, el) })}
                  className={`flex flex-col items-center gap-1 rounded-control py-2 type-caption ${CHOICE(on)}`}
                >
                  <ElementEmblem element={el} size={32} />
                  {ELEMENT_LABELS[el]}
                </button>
              )
            })}
          </div>
        </Group>

        <Group title={COPY.tier}>
          <div className="flex flex-wrap gap-2">
            {TIER_ORDER.map((t) => {
              const on = filters.tiers.includes(t)
              return (
                <button
                  key={t}
                  type="button"
                  aria-pressed={on}
                  onClick={() => onChange({ ...filters, tiers: toggle(filters.tiers, t) })}
                  className={`flex h-10 items-center gap-2 rounded-pill px-4 type-meta-strong ${CHOICE(on)}`}
                >
                  <span
                    aria-hidden="true"
                    className="size-2.5 rotate-45 border-[1.5px]"
                    style={{ borderColor: TIER_COLOR[t], background: on ? TIER_COLOR[t] : 'none' }}
                  />
                  {TIER_LABELS[t]}
                </button>
              )
            })}
          </div>
        </Group>

        <Group title={COPY.sign}>
          <div className="grid grid-cols-6 gap-1.5">
            {SIGN_ORDER.map((s) => {
              const on = filters.sign === s
              return (
                <button
                  key={s}
                  type="button"
                  aria-pressed={on}
                  aria-label={SIGN_LABELS[s]}
                  title={SIGN_LABELS[s]}
                  onClick={() => onChange({ ...filters, sign: on ? null : s })}
                  className={`flex h-11 items-center justify-center rounded-control text-[1.125rem] ${CHOICE(on)}`}
                >
                  {SIGN_GLYPHS[s]}
                </button>
              )
            })}
          </div>
        </Group>

        <Group title={COPY.state}>
          <div className="flex flex-wrap gap-2">
            {(Object.keys(STATE_LABELS) as EntryState[]).map((s) => (
              <button
                key={s}
                type="button"
                aria-pressed={filters.state === s}
                onClick={() => onChange({ ...filters, state: s })}
                className={`h-10 rounded-pill px-4 type-meta-strong ${CHOICE(filters.state === s)}`}
              >
                {STATE_LABELS[s]}
              </button>
            ))}
          </div>
        </Group>

        <Switch
          checked={filters.onlyOwned}
          onChange={(onlyOwned) => onChange({ ...filters, onlyOwned })}
        >
          {COPY.onlyOwned}
        </Switch>
      </div>

      {/* Fermi in fondo al foglio anche quando i filtri scorrono */}
      <div className="backdrop-blur-sm sticky bottom-0 z-10 mt-5 flex items-center gap-4 border-t border-line-soft bg-surface px-5 py-3">
        <button
          type="button"
          onClick={() => onChange(NO_FILTERS)}
          className="hit-area relative cursor-pointer border-0 bg-transparent p-0 text-gold-bright type-meta-strong"
        >
          {COPY.reset}
        </button>
        <GoldButton onClick={onClose} className="flex-1" aria-live="polite">
          {COPY.show(resultCount)}
        </GoldButton>
      </div>
    </Dialog>
  )
}

/** Un gruppo di filtri con il suo titolo. */
function Group({ title, children }: { title: string; children: ReactNode }) {
  return (
    <fieldset className="m-0 flex flex-col gap-2 border-0 p-0">
      <legend className="mb-2 type-eyebrow tracking-[0.12em] text-text-muted uppercase">
        {title}
      </legend>
      {children}
    </fieldset>
  )
}
