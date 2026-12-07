import type { ReactNode } from 'react'
import { TilePanel } from '@/components/panels/TilePanel'
import { MEDIA } from '@/config/breakpoints'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { GoldButton } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { GuardedLink } from '@/features/backoffice/components/UnsavedGuard'
import { BACKOFFICE_COPY } from '@/features/backoffice/messages'

/*
 * Mattoni comuni del backoffice: ogni sezione è un elenco (testata, barra dei filtri, tabella) e
 * ogni oggetto si modifica in una pagina dello stesso tipo (percorso, sezioni del modulo, anteprima
 * a destra, barra Salva fissa in fondo, zona pericolosa). Stessi posti, stesse parole ovunque.
 */

/** Pagina di elenco: alta quanto lo schermo su desktop, la tabella scorre dentro. */
export function ListPage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-4 pb-6 lg:h-dvh lg:px-8 lg:pt-[calc(var(--shell-top)+1.75rem)]">
      <title>{`${title} · Backoffice · Zodiax Arena`}</title>
      {children}
    </main>
  )
}

/** Un passo del percorso ("Pacchetti › Zenit"). */
export interface Crumb {
  label: string
  to?: string
}

/**
 * Testata di una pagina: percorso (nelle pagine di modifica), titolo, una riga che spiega, e a
 * destra l'azione principale (es. «Nuovo pacchetto»).
 */
export function AdminHeader({
  crumbs,
  title,
  description,
  meta,
  action,
}: {
  crumbs?: Crumb[]
  title: string
  description?: ReactNode
  /** Etichette accanto al titolo (stato dell'oggetto). */
  meta?: ReactNode
  action?: ReactNode
}) {
  return (
    <header className="flex shrink-0 flex-col gap-2">
      {crumbs && (
        <nav aria-label="Percorso" className="flex flex-wrap items-center gap-2 type-meta">
          {crumbs.map((crumb, i) => (
            <span key={crumb.label} className="flex items-center gap-2">
              {i > 0 && <Icon name="avanti" size={14} className="text-text-muted" />}
              {crumb.to ? (
                <GuardedLink
                  to={crumb.to}
                  className="hit-area relative text-gold-bright no-underline type-meta-strong hover:underline"
                >
                  {crumb.label}
                </GuardedLink>
              ) : (
                <span className="text-text-soft">{crumb.label}</span>
              )}
            </span>
          ))}
        </nav>
      )}
      <div className="flex flex-wrap items-end justify-between gap-x-6 gap-y-3">
        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-3">
            <h1 className="text-text type-h1-m xl:type-h1">{title}</h1>
            {meta}
          </div>
          {description && <p className="mt-1 max-w-3xl text-text-soft type-meta">{description}</p>}
        </div>
        {action}
      </div>
    </header>
  )
}

/** Barra dei filtri sopra la tabella: ricerca, filtri, «Azzera» e, a destra, quanti sono. */
export function Toolbar({ children, count }: { children: ReactNode; count: string }) {
  return (
    <div className="mt-5 flex shrink-0 flex-wrap items-center gap-3">
      {children}
      <span className="ml-auto text-text-soft tabular-nums type-meta" aria-live="polite">
        {count}
      </span>
    </div>
  )
}

/** Una colonna della tabella. */
export interface Column<T> {
  header: string
  render: (row: T) => ReactNode
  /** Allineamento a destra (numeri, prezzi). */
  end?: boolean
  /** Su telefono è il titolo della scheda (nome della carta, del pacchetto, della missione). */
  primary?: boolean
  /** Su telefono non si mostra nella scheda (si vede nella pagina di modifica). */
  phoneHidden?: boolean
}

/**
 * Tabella del backoffice: intestazione ferma, righe che scorrono dentro il pannello, larghe come
 * dice `template` (colonne CSS grid). Tutta la riga apre la modifica (un collegamento la copre: la
 * tastiera ci arriva con Tab, gli screen reader leggono `rowLabel`). Le righe spente sono attenuate.
 */
export function AdminTable<T>({
  label,
  columns,
  template,
  minWidth = '60rem',
  rows,
  rowKey,
  rowHref,
  rowLabel,
  muted,
  empty,
}: {
  label: string
  columns: Column<T>[]
  template: string
  minWidth?: string
  rows: T[]
  rowKey: (row: T) => string | number
  rowHref: (row: T) => string
  rowLabel: (row: T) => string
  muted?: (row: T) => boolean
  empty: ReactNode
}) {
  const grid = { gridTemplateColumns: template }
  const isTablet = useMediaQuery(MEDIA.tablet)

  // Telefono: niente tabella larga da scorrere di lato; ogni riga è una scheda con la colonna
  // principale in alto e le altre sotto, ognuna con la sua etichetta. Tutta la scheda apre la modifica.
  if (!isTablet) {
    const main = columns.find((c) => c.primary) ?? columns[0]
    const rest = columns.filter((c) => c !== main && !c.phoneHidden)
    return (
      <TilePanel aria-label={label} className="mt-4">
        {rows.length === 0 ? (
          <div className="px-5 py-10 text-center text-text-muted type-body">{empty}</div>
        ) : (
          <ul className="flex flex-col px-3 py-2">
            {rows.map((row) => (
              <li
                key={rowKey(row)}
                className={`relative flex flex-col gap-2 rounded-control border-t border-line-soft px-2 py-3 first:border-t-0 active:bg-surface-3/35 ${muted?.(row) ? 'opacity-60' : ''}`}
              >
                <div className="min-w-0 pr-1">{main.render(row)}</div>
                <dl className="m-0 flex flex-wrap items-center gap-x-4 gap-y-1.5">
                  {rest.map((c) => (
                    <div key={c.header} className="flex min-w-0 items-center gap-1.5">
                      <dt className="tracking-[0.06em] text-text-muted uppercase type-caption">
                        {c.header}
                      </dt>
                      <dd className="m-0 min-w-0">{c.render(row)}</dd>
                    </div>
                  ))}
                </dl>
                <GuardedLink
                  to={rowHref(row)}
                  aria-label={rowLabel(row)}
                  className="absolute inset-0 rounded-control focus-visible:outline-2 focus-visible:outline-gold-bright"
                />
              </li>
            ))}
          </ul>
        )}
      </TilePanel>
    )
  }

  return (
    <TilePanel
      aria-label={label}
      className="tile-panel--scroll mt-4 flex min-h-0 flex-[0_1_auto] flex-col [&>.tile-panel\_\_content]:flex [&>.tile-panel\_\_content]:min-h-0 [&>.tile-panel\_\_content]:flex-1 [&>.tile-panel\_\_content]:flex-col"
    >
      <div className="flex min-h-0 flex-1 [scrollbar-width:none] flex-col overflow-x-auto px-5 pt-3 pb-2 [&::-webkit-scrollbar]:hidden">
        <div className="flex min-h-0 flex-1 flex-col" style={{ minWidth }}>
          <div
            aria-hidden="true"
            style={grid}
            className="grid shrink-0 items-center gap-x-3 border-b border-line-soft px-2 pb-3 type-label text-text-muted uppercase"
          >
            {columns.map((c) => (
              <span key={c.header} className={c.end ? 'text-right' : ''}>
                {c.header}
              </span>
            ))}
          </div>
          {rows.length === 0 ? (
            <div className="py-10 text-center text-text-muted type-body">{empty}</div>
          ) : (
            <ul className="-mr-3 min-h-0 flex-1 overflow-y-auto overscroll-contain pr-3">
              {rows.map((row) => (
                <li
                  key={rowKey(row)}
                  style={grid}
                  className={`relative grid items-center gap-x-3 rounded-control border-t border-line-soft px-2 py-2.5 transition-colors first:border-t-0 hover:bg-surface-3/35 ${muted?.(row) ? 'opacity-60' : ''}`}
                >
                  {columns.map((c) => (
                    <span key={c.header} className={`min-w-0 ${c.end ? 'text-right' : ''}`}>
                      {c.render(row)}
                    </span>
                  ))}
                  <GuardedLink
                    to={rowHref(row)}
                    aria-label={rowLabel(row)}
                    className="absolute inset-0 rounded-control focus-visible:outline-2 focus-visible:outline-gold-bright"
                  />
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </TilePanel>
  )
}

/** Toni delle etichette di stato: sempre con il testo, mai solo il colore. */
const BADGE = {
  success: 'text-success inset-ring-success/45 bg-success/10',
  warning: 'text-warning inset-ring-warning/45 bg-warning/10',
  muted: 'text-text-muted inset-ring-text-muted/40 bg-text-muted/10',
  gold: 'text-gold-bright inset-ring-gold/50 bg-gold/10',
} as const

/** Etichetta di stato (Attiva, In vendita, Programmato, Ritirato, Tolta). */
export function StatusBadge({ tone, children }: { tone: keyof typeof BADGE; children: ReactNode }) {
  return (
    <span
      className={`inline-flex h-6 shrink-0 items-center gap-1.5 rounded-pill px-2.5 whitespace-nowrap inset-ring type-meta-strong ${BADGE[tone]}`}
    >
      <span aria-hidden="true" className="size-1.5 rounded-full bg-current" />
      {children}
    </span>
  )
}

/**
 * Pagina di modifica: il modulo a sinistra, diviso in sezioni, e a destra l'anteprima ferma mentre
 * si scorre. Lascia spazio in fondo alla barra Salva.
 */
export function EditPage({
  title,
  header,
  children,
  aside,
}: {
  title: string
  header: ReactNode
  children: ReactNode
  aside?: ReactNode
}) {
  return (
    <main className="mx-auto flex w-full max-w-[84rem] flex-col px-4 pt-4 pb-28 max-sm:pb-56 lg:px-8 lg:pt-[calc(var(--shell-top)+1.75rem)]">
      <title>{`${title} · Backoffice · Zodiax Arena`}</title>
      {header}
      <div
        className={`mt-6 grid items-start gap-6 ${aside ? 'xl:grid-cols-[minmax(0,1fr)_21rem]' : ''}`}
      >
        <div className="flex min-w-0 flex-col gap-6">{children}</div>
        {aside && (
          <aside className="flex flex-col gap-3 xl:sticky xl:top-[calc(var(--shell-top)+1.75rem)]">
            {aside}
          </aside>
        )}
      </div>
    </main>
  )
}

/** Una sezione del modulo: titolo, una riga che spiega, i campi. */
export function FormSection({
  title,
  description,
  children,
}: {
  title: string
  description?: ReactNode
  children: ReactNode
}) {
  return (
    <TilePanel aria-label={title}>
      <div className="flex flex-col gap-5 px-5 py-5 md:px-6">
        <div className="flex flex-col gap-1">
          <h2 className="type-eyebrow tracking-[0.14em] text-gold uppercase">{title}</h2>
          {description && <p className="text-text-muted type-meta">{description}</p>}
        </div>
        {children}
      </div>
    </TilePanel>
  )
}

/** Titolo dell'anteprima a destra. */
export function AsideTitle({ children }: { children: ReactNode }) {
  return (
    <span className="text-center type-eyebrow tracking-[0.14em] text-gold uppercase">
      {children}
    </span>
  )
}

/**
 * Barra Salva, ferma in fondo allo schermo (accanto al menu): compare solo quando c'è qualcosa da
 * salvare, dice cosa manca se non si può ancora, e ha Annulla e Salva sempre negli stessi posti.
 */
export function SaveBar({
  visible,
  isNew = false,
  problem,
  saving,
  canSave,
  saveLabel = BACKOFFICE_COPY.saveBar.save,
  onSave,
  onCancel,
}: {
  visible: boolean
  isNew?: boolean
  /** Cosa manca per salvare; senza, «Modifiche non salvate». */
  problem?: string | null
  saving: boolean
  canSave: boolean
  saveLabel?: string
  onSave: () => void
  onCancel: () => void
}) {
  const COPY = BACKOFFICE_COPY.saveBar
  if (!visible) return null
  return (
    <div className="fixed right-0 bottom-(--shell-bottom) left-0 z-30 border-t border-gold/50 bg-bg-deep/95 backdrop-blur-glass motion-safe:animate-enter lg:left-60">
      <div className="mx-auto flex max-w-[84rem] flex-wrap items-center gap-x-6 gap-y-3 px-4 py-3.5 lg:px-8">
        <p
          aria-live="polite"
          className={`flex min-w-0 flex-1 items-center gap-2 type-meta-strong ${problem ? 'text-danger-soft' : 'text-text'}`}
        >
          <Icon name={problem ? 'avviso' : 'modifica'} size={16} className="shrink-0" />
          {problem ?? (isNew ? COPY.newItem : COPY.unsaved)}
        </p>
        {/* Telefono: il pulsante d'oro a tutta larghezza (il testo, es. «Crea l'amministratore», non
            ci stava accanto ad Annulla), Annulla sotto */}
        <span className="flex gap-3 max-sm:w-full max-sm:flex-col-reverse max-sm:gap-2">
          <SecondaryButton onClick={onCancel} className="w-36 max-sm:w-full">
            {COPY.cancel}
          </SecondaryButton>
          <GoldButton
            onClick={onSave}
            disabled={!canSave}
            busy={saving}
            className="min-w-56 px-8 max-sm:w-full max-sm:min-w-0 max-sm:px-4"
          >
            {saveLabel}
          </GoldButton>
        </span>
      </div>
    </div>
  )
}

/** Zona pericolosa: le azioni che tolgono qualcosa, separate dal modulo, ognuna con la sua spiegazione. */
export function DangerZone({ children }: { children: ReactNode }) {
  return (
    <section
      aria-label={BACKOFFICE_COPY.danger}
      className="flex flex-col gap-1 rounded-control px-5 py-4 inset-ring inset-ring-danger-soft/35 md:px-6"
    >
      <h2 className="type-eyebrow tracking-[0.14em] text-danger-soft uppercase">
        {BACKOFFICE_COPY.danger}
      </h2>
      <div className="flex flex-col divide-y divide-line-soft">{children}</div>
    </section>
  )
}

/** Un'azione della zona pericolosa: cosa fa e il pulsante. */
export function DangerAction({
  title,
  text,
  action,
}: {
  title: string
  text: string
  action: ReactNode
}) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-x-6 gap-y-2 py-3">
      <div className="min-w-0 flex-1 basis-64">
        <p className="text-text type-body-strong">{title}</p>
        <p className="text-text-muted type-meta">{text}</p>
      </div>
      {action}
    </div>
  )
}

/** Un campo che si legge e non si scrive (derivato, o bloccato dopo la creazione). */
export function LockedField({
  label,
  value,
  hint,
}: {
  label: string
  value: string
  hint?: string
}) {
  return (
    <div className="flex flex-col gap-2">
      <span className="text-text-soft type-meta-strong">{label}</span>
      <span className="flex h-11 items-center justify-between gap-3 rounded-control bg-field-bg/50 px-4 text-text-soft inset-ring inset-ring-text/15 type-body">
        <span className="truncate">{value}</span>
        <Icon name="bloccato" size={16} className="shrink-0 text-text-muted" />
      </span>
      {hint && <span className="text-text-muted type-caption">{hint}</span>}
    </div>
  )
}
