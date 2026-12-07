import { useState } from 'react'
import { PATHS, backofficePackPath } from '@/app/paths'
import { CreditAmount } from '@/components/ui/CreditAmount'
import { GoldLink } from '@/components/ui/GoldButton'
import { SearchField } from '@/components/ui/SearchField'
import { SelectField } from '@/components/ui/SelectField'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import type { BackofficePack } from '@/features/backoffice/api'
import {
  AdminHeader,
  AdminTable,
  ListPage,
  StatusBadge,
  Toolbar,
  type Column,
} from '@/features/backoffice/components/AdminLayout'
import { BACKOFFICE_COPY } from '@/features/backoffice/messages'
import { PACK_TONE, packStateOf, toDateInput, type PackState } from '@/features/backoffice/packForm'
import { useBackofficePacks } from '@/features/backoffice/queries'
import { SlotTokens } from '@/features/shop/components/SlotTokens'

const COPY = BACKOFFICE_COPY.packs

/**
 * Backoffice · Pacchetti (S13, schema comune): testata con «Nuovo pacchetto», ricerca e stato, la
 * tabella nell'ordine del Negozio (struttura con i gettoni, prezzo, limite, uscita, stato). Un clic
 * sulla riga apre il pacchetto.
 */
export function BackofficePacksPage() {
  const packs = useBackofficePacks()
  const [query, setQuery] = useState('')
  const [state, setState] = useState<'ALL' | PackState>('ALL')
  // "Adesso" per lo stato: fermo per tutta la vita della pagina
  const [now] = useState(() => Date.now())

  const sorted = [...packs].sort((a, b) => a.sortOrder - b.sortOrder || a.id - b.id)
  const q = query.trim().toLowerCase()
  const shown = sorted.filter(
    (p) =>
      (!q || p.name.toLowerCase().includes(q) || p.code.toLowerCase().includes(q)) &&
      (state === 'ALL' || packStateOf(p, now) === state),
  )
  const filtered = q !== '' || state !== 'ALL'
  const reset = (
    <TertiaryButton
      icon="chiudi"
      onClick={() => {
        setQuery('')
        setState('ALL')
      }}
    >
      {BACKOFFICE_COPY.catalog.reset}
    </TertiaryButton>
  )

  const columns: Column<BackofficePack>[] = [
    {
      header: COPY.columns.order,
      render: (p) => (
        <span className="text-text-soft tabular-nums type-meta-strong">{p.sortOrder}</span>
      ),
    },
    {
      header: COPY.columns.pack,
      primary: true,
      render: (p) => (
        <span className="flex min-w-0 flex-col">
          <span className="truncate text-text type-body-strong">{p.name}</span>
          <span className="font-mono tracking-wide truncate text-[0.75rem] text-text-muted">
            {p.code}
          </span>
        </span>
      ),
    },
    {
      header: COPY.columns.structure,
      render: (p) => (
        <span className="flex flex-wrap items-center gap-2">
          <SlotTokens slots={p.slots.map((s) => s.slotType)} size={14} />
          <span className="text-text-muted type-caption">{COPY.cards(p.slots.length)}</span>
        </span>
      ),
    },
    {
      header: COPY.columns.price,
      end: true,
      render: (p) => <CreditAmount amount={p.price} size="s" label={false} />,
    },
    {
      header: COPY.columns.limit,
      render: (p) => (
        <span className="text-text-soft type-meta">{COPY.limits[p.purchaseLimit]}</span>
      ),
    },
    {
      header: COPY.columns.release,
      render: (p) => (
        <span className="text-text-soft tabular-nums type-meta">
          {p.releasedAt ? toDateInput(p.releasedAt).split('-').reverse().join('/') : COPY.now}
        </span>
      ),
    },
    {
      header: COPY.columns.state,
      render: (p) => {
        const s = packStateOf(p, now)
        return <StatusBadge tone={PACK_TONE[s]}>{COPY.state[s]}</StatusBadge>
      },
    },
  ]

  return (
    <ListPage title={COPY.title}>
      <AdminHeader
        title={COPY.title}
        description={COPY.description}
        action={
          <GoldLink to={PATHS.backofficeNewPack} className="w-56">
            {COPY.newPack}
          </GoldLink>
        }
      />
      <Toolbar count={COPY.count(shown.length, packs.length)}>
        <SearchField
          label={COPY.search}
          placeholder={COPY.search}
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          className="w-72 max-sm:w-full"
        />
        <SelectField
          variant="filter"
          label={BACKOFFICE_COPY.catalog.state}
          placeholder={BACKOFFICE_COPY.catalog.allStates}
          options={[
            { value: 'ALL', label: BACKOFFICE_COPY.catalog.allStates },
            { value: 'onSale', label: COPY.state.onSale },
            { value: 'scheduled', label: COPY.state.scheduled },
            { value: 'retired', label: COPY.state.retired },
          ]}
          value={state}
          onValueChange={(v) => setState(v as 'ALL' | PackState)}
        />
        {filtered && reset}
      </Toolbar>
      <AdminTable
        label={COPY.title}
        columns={columns}
        template="3rem minmax(10rem,1fr) minmax(10rem,1.2fr) 6rem 8.5rem 6.5rem 8.5rem"
        minWidth="56rem"
        rows={shown}
        rowKey={(p) => p.id}
        rowHref={(p) => backofficePackPath(p.id)}
        rowLabel={(p) => `${BACKOFFICE_COPY.catalog.edit} ${p.name}`}
        muted={(p) => !p.active}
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
