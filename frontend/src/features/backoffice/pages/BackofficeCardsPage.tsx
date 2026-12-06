import { useMemo, useState } from 'react'
import { Link } from 'react-router'
import { PATHS, backofficeCardPath } from '@/app/paths'
import { GameCard } from '@/components/game/GameCard'
import { TilePanel } from '@/components/panels/TilePanel'
import { GoldLink } from '@/components/ui/GoldButton'
import { Icon, type IconName } from '@/components/ui/Icon'
import { Pill } from '@/components/ui/Pill'
import { SearchField } from '@/components/ui/SearchField'
import { SelectField } from '@/components/ui/SelectField'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import type { Element, Tier } from '@/domain/game'
import { ELEMENT_LABELS, PLANET_LABELS, SIGN_LABELS, TIER_LABELS } from '@/domain/labels'
import type { BackofficeCard } from '@/features/backoffice/api'
import { BACKOFFICE_COPY } from '@/features/backoffice/messages'
import { useBackofficeCards } from '@/features/backoffice/queries'
import { StatPills } from '@/features/decks/components/StatPills'

const COPY = BACKOFFICE_COPY.catalog

/** Colore del testo per rarità (come nella Collezione). */
const TIER_TEXT: Record<Tier, string> = {
  COMMON: 'text-tier-comune-text',
  RARE: 'text-tier-rara-text',
  EPIC: 'text-tier-epica-text',
  LEGENDARY: 'text-tier-leggendaria-text',
  ASCENDANT: 'text-tier-ascendente-text',
}

/** Icona di ogni elemento. */
const ELEMENT_ICON: Record<Element, IconName> = {
  FIRE: 'fuoco',
  WATER: 'acqua',
  EARTH: 'terra',
  AIR: 'aria',
}

/** Colonne della tabella: numero, carta, rarità, elemento, casa, valori, stato, azione. */
const GRID =
  'grid grid-cols-[3.5rem_minmax(12rem,1fr)_8.5rem_7.5rem_3.5rem_11rem_8rem_5.5rem] items-center gap-x-4'

/** Filtri della tabella; "ALL" vuol dire nessun filtro. */
interface Filters {
  query: string
  planet: string
  sign: string
  element: string
  state: 'ALL' | 'ACTIVE' | 'INACTIVE'
}

const NO_FILTERS: Filters = { query: '', planet: 'ALL', sign: 'ALL', element: 'ALL', state: 'ALL' }

const matches = (entry: BackofficeCard, f: Filters) => {
  const { card } = entry
  const q = f.query.trim().toLowerCase()
  return (
    (!q || card.name.toLowerCase().includes(q) || entry.number.toLowerCase().includes(q)) &&
    (f.planet === 'ALL' || card.planet === f.planet) &&
    (f.sign === 'ALL' || card.sign === f.sign) &&
    (f.element === 'ALL' || card.element === f.element) &&
    (f.state === 'ALL' || (f.state === 'ACTIVE') === entry.active)
  )
}

/**
 * Backoffice · Catalogo (S12, tavola Backoffice-Carte): le Creature o gli Ascendenti in una tabella
 * con ricerca e filtri, compresa la colonna dello stato (le carte tolte restano qui, si possono
 * rimettere). «Modifica» apre la carta. La pagina sta in uno schermo: scorre solo la tabella.
 *
 * Differenze dalla tavola, perché il backend non le prevede: niente colonna «Regole» (i valori li
 * calcola il server dal segno e dal pianeta, non si scrivono) e niente filtro per Casa (c'è solo la I).
 */
export function BackofficeCardsPage({ kind }: { kind: 'CREATURE' | 'ASCENDANT' }) {
  const { cards } = useBackofficeCards()
  const [filters, setFilters] = useState<Filters>(NO_FILTERS)
  const creatures = kind === 'CREATURE'

  const ofKind = useMemo(
    () =>
      cards
        .filter((c) => c.card.type === kind)
        .sort((a, b) => a.number.localeCompare(b.number, 'it', { numeric: true })),
    [cards, kind],
  )
  const shown = ofKind.filter((c) => matches(c, filters))
  const creatureCount = cards.filter((c) => c.card.type === 'CREATURE').length
  const ascendantCount = cards.length - creatureCount
  const off = cards.filter((c) => !c.active).length
  const filtered = JSON.stringify(filters) !== JSON.stringify(NO_FILTERS)
  const set = (patch: Partial<Filters>) => setFilters((f) => ({ ...f, ...patch }))

  const all = (label: string) => [{ value: 'ALL', label }]
  const options = {
    planet: [
      ...all(COPY.all),
      ...Object.entries(PLANET_LABELS).map(([value, label]) => ({ value, label })),
    ],
    sign: [
      ...all(COPY.all),
      ...Object.entries(SIGN_LABELS).map(([value, label]) => ({ value, label })),
    ],
    element: [
      ...all(COPY.all),
      ...Object.entries(ELEMENT_LABELS).map(([value, label]) => ({ value, label })),
    ],
    state: [
      ...all(COPY.allStates),
      { value: 'ACTIVE', label: COPY.active },
      { value: 'INACTIVE', label: COPY.inactive },
    ],
  }

  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-5 pb-6 md:pt-[calc(var(--shell-top)+1.5rem)] xl:h-dvh xl:px-8">
      <title>{`${creatures ? COPY.title : COPY.ascendantsTitle} · Backoffice · Zodiax Arena`}</title>
      <header className="flex shrink-0 flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-text type-h1-m xl:type-h1">
            {creatures ? COPY.title : COPY.ascendantsTitle}
          </h1>
          <p className="mt-1 text-text-soft type-meta">
            {COPY.summary(creatureCount, ascendantCount, off)}
          </p>
        </div>
        <GoldLink
          to={`${PATHS.backofficeNewCard}${creatures ? '' : '?tipo=ASCENDANT'}`}
          className="w-56"
        >
          {creatures ? COPY.newCard : COPY.newAscendant}
        </GoldLink>
      </header>

      <div className="mt-5 flex shrink-0 flex-wrap items-center gap-3">
        <SearchField
          label={COPY.search}
          placeholder={COPY.search}
          value={filters.query}
          onChange={(e) => set({ query: e.target.value })}
          className="w-72"
        />
        {creatures && (
          <SelectField
            variant="filter"
            label={COPY.planet}
            placeholder={COPY.all}
            options={options.planet}
            value={filters.planet}
            onValueChange={(planet) => set({ planet })}
          />
        )}
        <SelectField
          variant="filter"
          label={COPY.sign}
          placeholder={COPY.all}
          options={options.sign}
          value={filters.sign}
          onValueChange={(sign) => set({ sign })}
        />
        <SelectField
          variant="filter"
          label={COPY.element}
          placeholder={COPY.all}
          options={options.element}
          value={filters.element}
          onValueChange={(element) => set({ element })}
        />
        <SelectField
          variant="filter"
          label={COPY.state}
          placeholder={COPY.allStates}
          options={options.state}
          value={filters.state}
          onValueChange={(state) => set({ state: state as Filters['state'] })}
        />
        {filtered && (
          <TertiaryButton icon="chiudi" onClick={() => setFilters(NO_FILTERS)}>
            {COPY.reset}
          </TertiaryButton>
        )}
        <span className="ml-auto text-text-soft tabular-nums type-meta" aria-live="polite">
          {COPY.count(shown.length, ofKind.length)}
        </span>
      </div>

      <TilePanel
        aria-label={creatures ? COPY.title : COPY.ascendantsTitle}
        className="tile-panel--scroll mt-4 flex min-h-0 flex-[0_1_auto] flex-col [&>.tile-panel\_\_content]:flex [&>.tile-panel\_\_content]:min-h-0 [&>.tile-panel\_\_content]:flex-1 [&>.tile-panel\_\_content]:flex-col"
      >
        {/* La tabella è larga: su schermi stretti scorre anche di lato, dentro il pannello */}
        <div className="flex min-h-0 flex-1 flex-col overflow-x-auto px-5 pt-3 pb-2">
          <div className="flex min-h-0 min-w-[66rem] flex-1 flex-col">
            <div
              aria-hidden="true"
              className={`${GRID} shrink-0 border-b border-line-soft pb-3 type-label text-text-muted uppercase`}
            >
              <span>{COPY.columns.number}</span>
              <span>{COPY.columns.card}</span>
              <span>{COPY.columns.tier}</span>
              <span>{COPY.columns.element}</span>
              <span>{COPY.columns.house}</span>
              <span>{COPY.columns.stats}</span>
              <span>{COPY.columns.state}</span>
              <span />
            </div>
            {shown.length === 0 ? (
              <p className="py-8 text-center text-text-muted type-body">{COPY.empty}</p>
            ) : (
              <ul className="-mr-3 min-h-0 flex-1 overflow-y-auto overscroll-contain pr-3">
                {shown.map((entry) => (
                  <CardRow key={entry.id} entry={entry} />
                ))}
              </ul>
            )}
          </div>
        </div>
      </TilePanel>
    </main>
  )
}

/** Una riga della tabella: le tolte dal catalogo sono attenuate, con la pillola «Tolta». */
function CardRow({ entry }: { entry: BackofficeCard }) {
  const { card, active } = entry
  return (
    <li
      className={`${GRID} relative border-t border-line-soft py-2.5 first:border-t-0 ${active ? '' : 'text-text-muted'}`}
    >
      <span className="text-text-soft tabular-nums type-meta-strong">{entry.number}</span>
      <span className="flex min-w-0 items-center gap-3">
        <GameCard size="xs" imageUrl={card.imageUrl} label={card.name} dimmed={!active} />
        <span className={`truncate type-body-strong ${active ? 'text-text' : ''}`}>
          {card.name}
        </span>
      </span>
      <span className={`flex items-center gap-1.5 type-meta-strong ${TIER_TEXT[card.tier]}`}>
        <span aria-hidden="true" className="size-1.5 rotate-45 bg-current" />
        {TIER_LABELS[card.tier]}
      </span>
      <span className="flex items-center gap-1.5 text-text-soft type-meta">
        <Icon name={ELEMENT_ICON[card.element]} size={16} className="text-gold" />
        {ELEMENT_LABELS[card.element]}
      </span>
      <span className="font-display text-text-soft type-meta-strong">{card.house ?? '—'}</span>
      <span>{card.type === 'CREATURE' ? <StatPills card={card} /> : '—'}</span>
      <span>
        {active ? (
          <span className="flex items-center gap-1.5 text-success type-meta">
            <Icon name="conferma" size={14} />
            {COPY.active}
          </span>
        ) : (
          <Pill tone="muted">{COPY.inactive}</Pill>
        )}
      </span>
      <Link
        to={backofficeCardPath(entry.id)}
        aria-label={`${COPY.edit} ${card.name}`}
        className="justify-self-end text-gold-bright no-underline type-meta-strong hover:underline"
      >
        {COPY.edit}
      </Link>
    </li>
  )
}
