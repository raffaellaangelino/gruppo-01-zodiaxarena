import { useState } from 'react'
import { PATHS, backofficeMissionPath } from '@/app/paths'
import { CreditAmount } from '@/components/ui/CreditAmount'
import { GoldLink } from '@/components/ui/GoldButton'
import { SearchField } from '@/components/ui/SearchField'
import { SelectField } from '@/components/ui/SelectField'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import type { BackofficeMission, MissionPeriod } from '@/features/backoffice/api'
import {
  AdminHeader,
  AdminTable,
  ListPage,
  StatusBadge,
  Toolbar,
  type Column,
} from '@/features/backoffice/components/AdminLayout'
import { BACKOFFICE_COPY } from '@/features/backoffice/messages'
import {
  PERIOD_LABELS,
  TYPE_LABELS,
  missionParameterText,
  missionRange,
} from '@/features/backoffice/missionText'
import { useBackofficeMissions } from '@/features/backoffice/queries'

const COPY = BACKOFFICE_COPY.missions

const PERIODS = Object.keys(PERIOD_LABELS) as MissionPeriod[]

/**
 * Backoffice · Missioni (schema comune): testata con «Nuova missione», le schede per periodo con il
 * conteggio, ricerca e stato, la tabella (titolo e codice, periodo, tipo e parametro, obiettivo,
 * ricompensa, validità, stato). Un clic sulla riga apre la missione.
 */
export function BackofficeMissionsPage() {
  const missions = useBackofficeMissions()
  const [period, setPeriod] = useState<'ALL' | MissionPeriod>('ALL')
  const [query, setQuery] = useState('')
  const [state, setState] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL')

  const order = (m: BackofficeMission) => PERIODS.indexOf(m.period) * 1000 + m.sortOrder
  const q = query.trim().toLowerCase()
  const shown = missions
    .filter(
      (m) =>
        (period === 'ALL' || m.period === period) &&
        (!q || m.title.toLowerCase().includes(q) || m.code.toLowerCase().includes(q)) &&
        (state === 'ALL' || (state === 'ACTIVE') === m.active),
    )
    .sort((a, b) => order(a) - order(b) || a.id - b.id)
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

  const columns: Column<BackofficeMission>[] = [
    {
      header: COPY.columns.mission,
      primary: true,
      render: (m) => (
        <span className="flex min-w-0 flex-col">
          <span className="truncate text-text type-body-strong">{m.title}</span>
          <span className="font-mono tracking-wide truncate text-[0.75rem] text-text-muted">
            {m.code}
          </span>
        </span>
      ),
    },
    {
      header: COPY.columns.period,
      render: (m) => <span className="text-text-soft type-meta">{PERIOD_LABELS[m.period]}</span>,
    },
    {
      header: COPY.columns.type,
      render: (m) => {
        const parameter = missionParameterText(m)
        return (
          <span className="text-text-soft type-meta">
            {TYPE_LABELS[m.type]}
            {parameter && <span className="text-text-muted"> · {parameter}</span>}
          </span>
        )
      },
    },
    {
      header: COPY.columns.target,
      end: true,
      render: (m) => <span className="text-text tabular-nums type-meta-strong">{m.target}</span>,
    },
    {
      header: COPY.columns.reward,
      end: true,
      render: (m) => <CreditAmount amount={m.reward} size="s" label={false} sign="+" />,
    },
    {
      header: COPY.columns.validity,
      render: (m) => (
        <span className="text-text-soft tabular-nums type-meta">
          {missionRange(m.validFrom, m.validTo)}
        </span>
      ),
    },
    {
      header: COPY.columns.state,
      render: (m) =>
        m.active ? (
          <StatusBadge tone="success">{COPY.active}</StatusBadge>
        ) : (
          <StatusBadge tone="muted">{COPY.inactive}</StatusBadge>
        ),
    },
  ]

  const tab = (value: 'ALL' | MissionPeriod, label: string, count: number) => (
    <button
      key={value}
      type="button"
      aria-pressed={period === value}
      onClick={() => setPeriod(value)}
      className={`inline-flex h-9 shrink-0 cursor-pointer items-center gap-2 rounded-pill border-0 px-3.5 type-meta-strong ${
        period === value
          ? 'bg-surface-3 text-gold-bright inset-ring inset-ring-gold/60'
          : 'bg-transparent text-text-soft inset-ring inset-ring-line-soft hover:text-text'
      }`}
    >
      {label}
      <span className="text-text-muted tabular-nums">{count}</span>
    </button>
  )

  return (
    <ListPage title={COPY.title}>
      <AdminHeader
        title={COPY.title}
        description={COPY.rule}
        action={
          <GoldLink to={PATHS.backofficeNewMission} className="w-56">
            {COPY.newMission}
          </GoldLink>
        }
      />
      <fieldset className="m-0 mt-5 flex min-w-0 shrink-0 flex-wrap gap-2 border-0 p-0">
        <legend className="sr-only">{COPY.periodFilter}</legend>
        {tab('ALL', COPY.allPeriods, missions.length)}
        {PERIODS.map((p) =>
          tab(p, PERIOD_LABELS[p], missions.filter((m) => m.period === p).length),
        )}
      </fieldset>
      <Toolbar count={BACKOFFICE_COPY.packs.count(shown.length, missions.length)}>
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
            { value: 'ACTIVE', label: COPY.active },
            { value: 'INACTIVE', label: COPY.inactive },
          ]}
          value={state}
          onValueChange={(v) => setState(v as typeof state)}
        />
        {filtered && reset}
      </Toolbar>
      <AdminTable
        label={COPY.title}
        columns={columns}
        template="minmax(11rem,1.6fr) 7.5rem minmax(9rem,1.2fr) 4.5rem 5rem 8.5rem 6.5rem"
        minWidth="58rem"
        rows={shown}
        rowKey={(m) => m.id}
        rowHref={(m) => backofficeMissionPath(m.id)}
        rowLabel={(m) => `${BACKOFFICE_COPY.catalog.edit} ${m.title}`}
        muted={(m) => !m.active}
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
