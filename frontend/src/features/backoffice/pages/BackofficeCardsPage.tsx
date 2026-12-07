import { useMemo, useState } from 'react'
import { PATHS, backofficeCardPath } from '@/app/paths'
import { GameCard } from '@/components/game/GameCard'
import { GoldLink } from '@/components/ui/GoldButton'
import { Icon, type IconName } from '@/components/ui/Icon'
import { SearchField } from '@/components/ui/SearchField'
import { SelectField } from '@/components/ui/SelectField'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import type { Element, Tier } from '@/domain/game'
import { ELEMENT_LABELS, PLANET_LABELS, SIGN_LABELS, TIER_LABELS } from '@/domain/labels'
import type { BackofficeCard } from '@/features/backoffice/api'
import {
  AdminHeader,
  AdminTable,
  ListPage,
  StatusBadge,
  Toolbar,
  type Column,
} from '@/features/backoffice/components/AdminLayout'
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

const options = (labels: Record<string, string>, all: string) => [
  { value: 'ALL', label: all },
  ...Object.entries(labels).map(([value, label]) => ({ value, label })),
]

/**
 * Backoffice · Carte e Ascendenti (S12, schema comune del backoffice): testata con «Nuova carta»,
 * barra dei filtri (ricerca per nome o numero, pianeta, segno, elemento, stato), tabella con lo stato
 * come etichetta; un clic sulla riga apre la carta. Le carte tolte restano qui, attenuate.
 */
export function BackofficeCardsPage({ kind }: { kind: 'CREATURE' | 'ASCENDANT' }) {
  const { cards } = useBackofficeCards()
  const [filters, setFilters] = useState<Filters>(NO_FILTERS)
  const creatures = kind === 'CREATURE'
  const title = creatures ? COPY.title : COPY.ascendantsTitle

  const ofKind = useMemo(
    () =>
      cards
        .filter((c) => c.card.type === kind)
        .sort((a, b) => a.number.localeCompare(b.number, 'it', { numeric: true })),
    [cards, kind],
  )
  const shown = ofKind.filter((c) => matches(c, filters))
  const off = ofKind.filter((c) => !c.active).length
  const filtered = JSON.stringify(filters) !== JSON.stringify(NO_FILTERS)
  const set = (patch: Partial<Filters>) => setFilters((f) => ({ ...f, ...patch }))
  const reset = (
    <TertiaryButton icon="chiudi" onClick={() => setFilters(NO_FILTERS)}>
      {COPY.reset}
    </TertiaryButton>
  )

  const creatureColumns: Column<BackofficeCard>[] = [
    {
      header: COPY.columns.house,
      phoneHidden: true,
      render: ({ card }) => (
        <span className="font-display text-text-soft type-meta-strong">{card.house}</span>
      ),
    },
    { header: COPY.columns.stats, render: ({ card }) => <StatPills card={card} /> },
  ]
  const columns: Column<BackofficeCard>[] = [
    {
      header: COPY.columns.number,
      render: (e) => (
        <span className="text-text-soft tabular-nums type-meta-strong">{e.number}</span>
      ),
    },
    {
      header: COPY.columns.card,
      primary: true,
      render: ({ card, active }) => (
        <span className="flex min-w-0 items-center gap-3">
          <GameCard size="xs" imageUrl={card.imageUrl} label={card.name} dimmed={!active} />
          <span className="truncate text-text type-body-strong">{card.name}</span>
        </span>
      ),
    },
    {
      header: COPY.columns.tier,
      render: ({ card }) => (
        <span className={`flex items-center gap-1.5 type-meta-strong ${TIER_TEXT[card.tier]}`}>
          <span aria-hidden="true" className="size-1.5 rotate-45 bg-current" />
          {TIER_LABELS[card.tier]}
        </span>
      ),
    },
    {
      header: COPY.columns.element,
      phoneHidden: true,
      render: ({ card }) => (
        <span className="flex items-center gap-1.5 text-text-soft type-meta">
          <Icon name={ELEMENT_ICON[card.element]} size={16} className="text-gold" />
          {ELEMENT_LABELS[card.element]}
        </span>
      ),
    },
    ...(creatures ? creatureColumns : []),
    {
      header: COPY.columns.state,
      render: (e) =>
        e.active ? (
          <StatusBadge tone="success">{COPY.active}</StatusBadge>
        ) : (
          <StatusBadge tone="muted">{COPY.inactive}</StatusBadge>
        ),
    },
  ]

  return (
    <ListPage title={title}>
      <AdminHeader
        title={title}
        description={creatures ? COPY.description : COPY.ascendantsDescription}
        meta={off > 0 && <StatusBadge tone="muted">{COPY.offCount(off)}</StatusBadge>}
        action={
          <GoldLink
            to={`${PATHS.backofficeNewCard}${creatures ? '' : '?tipo=ASCENDANT'}`}
            className="w-56"
          >
            {creatures ? COPY.newCard : COPY.newAscendant}
          </GoldLink>
        }
      />
      <Toolbar count={COPY.count(shown.length, ofKind.length)}>
        <SearchField
          label={COPY.search}
          placeholder={COPY.search}
          value={filters.query}
          onChange={(e) => set({ query: e.target.value })}
          className="w-72 max-sm:w-full"
        />
        {creatures && (
          <SelectField
            variant="filter"
            label={COPY.planet}
            placeholder={COPY.all}
            options={options(PLANET_LABELS, COPY.all)}
            value={filters.planet}
            onValueChange={(planet) => set({ planet })}
          />
        )}
        <SelectField
          variant="filter"
          label={COPY.sign}
          placeholder={COPY.all}
          options={options(SIGN_LABELS, COPY.all)}
          value={filters.sign}
          onValueChange={(sign) => set({ sign })}
        />
        <SelectField
          variant="filter"
          label={COPY.element}
          placeholder={COPY.all}
          options={options(ELEMENT_LABELS, COPY.all)}
          value={filters.element}
          onValueChange={(element) => set({ element })}
        />
        <SelectField
          variant="filter"
          label={COPY.state}
          placeholder={COPY.allStates}
          options={[
            { value: 'ALL', label: COPY.allStates },
            { value: 'ACTIVE', label: COPY.active },
            { value: 'INACTIVE', label: COPY.inactive },
          ]}
          value={filters.state}
          onValueChange={(state) => set({ state: state as Filters['state'] })}
        />
        {filtered && reset}
      </Toolbar>
      <AdminTable
        label={title}
        columns={columns}
        template={
          creatures
            ? '3rem minmax(11rem,1fr) 8rem 7rem 3rem 10.5rem 8.5rem'
            : '3.5rem minmax(12rem,1fr) 8.5rem 7.5rem 8.5rem'
        }
        minWidth={creatures ? '58rem' : '44rem'}
        rows={shown}
        rowKey={(e) => e.id}
        rowHref={(e) => backofficeCardPath(e.id)}
        rowLabel={(e) => `${COPY.edit} ${e.card.name}`}
        muted={(e) => !e.active}
        empty={
          <span className="flex flex-col items-center gap-3">
            {COPY.empty}
            {filtered && reset}
          </span>
        }
      />
    </ListPage>
  )
}
