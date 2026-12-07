import { useEffect, useId, useRef, useState } from 'react'
import { TilePanel } from '@/components/panels/TilePanel'
import { Icon } from '@/components/ui/Icon'
import type { DeckListDto } from '@/features/decks/dto'
import { SKY_COPY } from '@/features/decks/messages'
import { usePresence } from '@/hooks/usePresence'

const COPY = SKY_COPY

/** Proprietà di {@link DeckSwitcher}. */
export interface DeckSwitcherProps {
  /** Nome mostrato: quello in modifica, se lo stai cambiando. */
  name: string
  decks: DeckListDto
  /** Cielo aperto; `'draft'` per un Cielo nuovo non ancora salvato. */
  current: number | 'draft'
  /** Modifiche non salvate: cambiare Cielo le perderebbe, quindi gli altri non si scelgono. */
  locked: boolean
  onSelect: (deckId: number) => void
  onNew: () => void
  /** Chiede di eliminare un Cielo (la conferma la mostra la pagina). */
  onDelete: (deck: { id: number; name: string }) => void
}

/**
 * I tuoi Cieli: il nome del Cielo aperto apre il pannello con tutti i Cieli (al massimo tre).
 * Ogni riga ha un punto verde se il Cielo è valido e ambra se è da correggere; premendola si apre
 * quel Cielo, quello aperto ha il segno. Il cestino della riga elimina proprio quel Cielo (con la
 * conferma), mai l'ultimo. In fondo "Nuovo Cielo", una bozza da salvare o annullare. Con modifiche
 * non salvate gli altri Cieli si spengono e il pannello dice perché. Si chiude con Esc, con un
 * clic fuori o scegliendo.
 */
export function DeckSwitcher({
  name,
  decks,
  current,
  locked,
  onSelect,
  onNew,
  onDelete,
}: DeckSwitcherProps) {
  const [open, setOpen] = useState(false)
  const pop = usePresence(open)
  const root = useRef<HTMLDivElement>(null)
  const panelId = useId()
  const isDraft = current === 'draft'
  const full = decks.items.length + (isDraft ? 1 : 0) >= decks.max
  const canDelete = decks.items.length > 1

  useEffect(() => {
    if (!open) return
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && setOpen(false)
    const onDown = (e: PointerEvent) => {
      if (!root.current?.contains(e.target as Node)) setOpen(false)
    }
    document.addEventListener('keydown', onKey)
    document.addEventListener('pointerdown', onDown)
    return () => {
      document.removeEventListener('keydown', onKey)
      document.removeEventListener('pointerdown', onDown)
    }
  }, [open])

  return (
    <div ref={root} className="relative">
      <button
        type="button"
        aria-expanded={open}
        aria-controls={panelId}
        aria-label={`${name}: i tuoi Cieli`}
        onClick={() => setOpen((v) => !v)}
        className="hit-area relative flex cursor-pointer items-center gap-2 border-0 bg-transparent p-0 font-display text-[1.25rem] font-bold tracking-[0.08em] text-text uppercase hover:text-gold-bright"
      >
        {name}
        <Icon
          name="espandi"
          size={16}
          className={`text-gold-bright transition-transform ${open ? 'rotate-180' : ''}`}
        />
      </button>

      {pop.mounted && (
        <TilePanel
          solid
          as="div"
          className={`absolute top-full left-0 z-30 mt-3 w-[22rem] origin-top-left ${pop.closing ? 'pointer-events-none motion-safe:animate-pop-out' : 'motion-safe:animate-pop-in'}`}
        >
          <div id={panelId} className="flex flex-col px-5 pt-4 pb-4">
            <p className="type-eyebrow tracking-[0.1em] text-gold uppercase">
              {COPY.deckChoiceLabel} · {COPY.deckCount(decks.items.length, decks.max)}
            </p>
            {locked && (
              <p className="mt-2 flex items-start gap-1.5 text-warning type-meta">
                <Icon name="info" size={14} className="mt-0.5 shrink-0" />
                {COPY.saveBeforeSwitch}
              </p>
            )}
            <ul className="mt-2 flex flex-col">
              {decks.items.map((deck) => {
                const active = deck.id === current
                return (
                  <li
                    key={deck.id}
                    className="flex items-center gap-1 border-t border-line-soft first:border-t-0"
                  >
                    <button
                      type="button"
                      aria-current={active ? 'true' : undefined}
                      disabled={!active && locked}
                      onClick={() => {
                        setOpen(false)
                        if (!active) onSelect(deck.id)
                      }}
                      className="flex min-w-0 flex-1 cursor-pointer items-center gap-3 rounded-thumb border-0 bg-transparent px-2 py-2.5 text-left hover:bg-surface-2/60 disabled:cursor-default disabled:opacity-45 disabled:hover:bg-transparent"
                    >
                      <span
                        aria-hidden="true"
                        className={`size-2 shrink-0 rounded-full ${deck.valid ? 'bg-success' : 'bg-warning'}`}
                      />
                      <span className="flex min-w-0 flex-1 flex-col">
                        <span
                          className={`truncate type-body-strong ${active ? 'text-gold-bright' : 'text-text'}`}
                        >
                          {deck.name}
                        </span>
                        <span className="text-text-muted type-meta">
                          {deck.valid ? COPY.valid : COPY.toFix}
                        </span>
                      </span>
                      {active && (
                        <Icon name="conferma" size={16} className="shrink-0 text-gold-bright" />
                      )}
                    </button>
                    {canDelete && (
                      <button
                        type="button"
                        aria-label={`Elimina ${deck.name}`}
                        title={`Elimina ${deck.name}`}
                        disabled={active && locked}
                        onClick={() => {
                          setOpen(false)
                          onDelete({ id: deck.id, name: deck.name })
                        }}
                        className="flex size-9 shrink-0 cursor-pointer items-center justify-center rounded-full border-0 bg-transparent text-text-muted hover:bg-danger/10 hover:text-danger disabled:cursor-default disabled:opacity-40"
                      >
                        <Icon name="elimina" size={16} />
                      </button>
                    )}
                  </li>
                )
              })}
              {isDraft && (
                <li className="flex items-center gap-3 border-t border-line-soft px-2 py-2.5">
                  <span
                    aria-hidden="true"
                    className="size-2 shrink-0 rotate-45 border border-gold-bright"
                  />
                  <span className="flex min-w-0 flex-1 flex-col">
                    <span className="truncate text-gold-bright type-body-strong">{name}</span>
                    <span className="text-text-muted type-meta">{COPY.draft}</span>
                  </span>
                  <Icon name="conferma" size={16} className="shrink-0 text-gold-bright" />
                </li>
              )}
            </ul>
            {!full && !isDraft && (
              <button
                type="button"
                onClick={() => {
                  setOpen(false)
                  onNew()
                }}
                disabled={locked}
                className="mt-2 flex cursor-pointer items-center gap-2 border-0 border-t border-line-soft bg-transparent px-2 pt-3 text-gold-bright type-meta-strong disabled:cursor-default disabled:opacity-45"
              >
                <Icon name="aggiungi" size={16} />
                {COPY.newDeckName}
              </button>
            )}
            {full && !isDraft && (
              <p className="mt-2 border-t border-line-soft px-2 pt-3 text-text-muted type-meta">
                {COPY.deckLimitShort(decks.max)}
              </p>
            )}
          </div>
        </TilePanel>
      )}
    </div>
  )
}
