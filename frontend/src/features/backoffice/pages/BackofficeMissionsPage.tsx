import { useState, type FormEvent } from 'react'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { CreditAmount } from '@/components/ui/CreditAmount'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { Switch } from '@/components/ui/Switch'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import { TextField } from '@/components/ui/TextField'
import { ELEMENT_LABELS } from '@/domain/labels'
import type { BackofficeMission, MissionPeriod } from '@/features/backoffice/api'
import { NewMissionDialog } from '@/features/backoffice/components/NewMissionDialog'
import { BACKOFFICE_COPY, missionErrorMessage } from '@/features/backoffice/messages'
import { PERIOD_LABELS, TYPE_LABELS } from '@/features/backoffice/missionText'
import { useBackofficeMissionActions, useBackofficeMissions } from '@/features/backoffice/queries'

const COPY = BACKOFFICE_COPY.missions

/** `AAAA-MM-GG` → `GG/MM/AAAA`. */
const showDate = (iso: string | null) => (iso ? iso.split('-').reverse().join('/') : null)

/** Il parametro del tipo, in parole ("10 round", "almeno 8 PV", "Acqua"). */
function parameterText(m: BackofficeMission): string | null {
  if (m.maxRounds !== null) return `${m.maxRounds} round`
  if (m.minPv !== null) return `almeno ${m.minPv} PV`
  if (m.element !== null) return ELEMENT_LABELS[m.element]
  return null
}

/**
 * Backoffice · Missioni. Nessuna tavola: stesso schema della pagina Missioni del gioco (a
 * sinistra giorno e settimana, a destra sfida speciale e mese), stessi pannelli che scorrono. Ogni
 * missione: titolo come lo vedono i giocatori, tipo e parametro, obiettivo, ricompensa, codice,
 * date; l'interruttore «Attiva» e «Date» (le sole cose che il backend lascia cambiare).
 * «Nuova missione» apre la finestra di creazione. Le missioni non si cancellano.
 */
export function BackofficeMissionsPage() {
  const missions = useBackofficeMissions()
  const [creating, setCreating] = useState(false)
  const [editingDates, setEditingDates] = useState<BackofficeMission | null>(null)
  const of = (period: MissionPeriod) =>
    missions
      .filter((m) => m.period === period)
      .sort((a, b) => a.sortOrder - b.sortOrder || a.id - b.id)
  const active = missions.filter((m) => m.active).length

  const panel = (period: MissionPeriod, className = '') => {
    const items = of(period)
    return (
      <ScrollPanel title={PERIOD_LABELS[period]} className={className}>
        {items.length === 0 ? (
          <li className="py-3 text-text-muted type-body">{COPY.empty}</li>
        ) : (
          items.map((m) => <MissionRow key={m.id} mission={m} onDates={() => setEditingDates(m)} />)
        )}
      </ScrollPanel>
    )
  }

  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-5 pb-6 md:pt-[calc(var(--shell-top)+1.5rem)] xl:h-dvh xl:px-8">
      <title>{`${COPY.title} · Backoffice · Zodiax Arena`}</title>
      <header className="flex shrink-0 flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-text type-h1-m xl:type-h1">{COPY.title}</h1>
          <p className="mt-1 text-text-soft type-meta">
            {COPY.summary(missions.length, active)} · {COPY.rule}
          </p>
        </div>
        <GoldButton onClick={() => setCreating(true)} className="w-56">
          {COPY.newMission}
        </GoldButton>
      </header>

      <div className="mt-6 grid min-h-0 flex-1 grid-cols-1 gap-6 xl:grid-cols-2">
        <div className="flex min-h-0 flex-col gap-6">
          {panel('DAILY')}
          {panel('WEEKLY')}
        </div>
        <div className="flex min-h-0 flex-col gap-6">
          {panel('SPECIAL_WEEKLY')}
          {panel('MONTHLY')}
        </div>
      </div>

      {creating && <NewMissionDialog missions={missions} onClose={() => setCreating(false)} />}
      {editingDates && <DatesDialog mission={editingDates} onClose={() => setEditingDates(null)} />}
    </main>
  )
}

/** Una missione: spenta si vede attenuata; l'interruttore la accende o la spegne subito. */
function MissionRow({ mission: m, onDates }: { mission: BackofficeMission; onDates: () => void }) {
  const toast = useToast()
  const { update } = useBackofficeMissionActions()
  const [error, setError] = useState<string | null>(null)
  const parameter = parameterText(m)
  const toggle = (next: boolean) => {
    setError(null)
    update.mutate(
      { id: m.id, patch: { active: next } },
      {
        onSuccess: () =>
          toast({ tone: 'success', title: next ? COPY.on : COPY.off, text: m.title }),
        onError: (e) => setError(missionErrorMessage(e)),
      },
    )
  }
  return (
    <li className="relative flex flex-col gap-1.5 border-t border-line-soft py-3 first:border-t-0">
      <div className="flex items-start gap-4">
        <span
          className={`min-w-0 flex-1 type-body-strong ${m.active ? 'text-text' : 'text-text-muted'}`}
        >
          {m.title}
        </span>
        <span className="flex shrink-0 items-center gap-3">
          <span aria-hidden="true">
            <CreditAmount
              amount={m.reward}
              size="s"
              label={false}
              sign="+"
              tone={m.active ? 'gold' : 'muted'}
            />
          </span>
          <span className="sr-only">{m.reward} crediti</span>
          <Switch checked={m.active} onChange={toggle}>
            <span className="sr-only">{`${COPY.active}: ${m.title}`}</span>
            <span aria-hidden="true" className="text-text-soft type-meta">
              {COPY.active}
            </span>
          </Switch>
        </span>
      </div>
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-text-muted type-meta">
        <span>
          {TYPE_LABELS[m.type]}
          {parameter && ` · ${parameter}`} · {COPY.target} {m.target}
        </span>
        <span className="font-mono tracking-wide text-[0.75rem]">{m.code}</span>
        <span>{COPY.range(showDate(m.validFrom), showDate(m.validTo))}</span>
        <TertiaryButton
          icon="scadenza"
          size="s"
          onClick={onDates}
          aria-label={COPY.datesTitle(m.title)}
        >
          {COPY.dates}
        </TertiaryButton>
      </div>
      {error && <FormAlert>{error}</FormAlert>}
    </li>
  )
}

/** Le date di validità: vuote vuol dire sempre. La fine non può venire prima dell'inizio. */
function DatesDialog({ mission, onClose }: { mission: BackofficeMission; onClose: () => void }) {
  const toast = useToast()
  const { update } = useBackofficeMissionActions()
  const [from, setFrom] = useState(mission.validFrom ?? '')
  const [to, setTo] = useState(mission.validTo ?? '')
  const ok = !from || !to || to >= from
  const changed = from !== (mission.validFrom ?? '') || to !== (mission.validTo ?? '')
  const submit = (event: FormEvent) => {
    event.preventDefault()
    if (!ok || !changed) return
    update.mutate(
      { id: mission.id, patch: { validFrom: from || null, validTo: to || null } },
      {
        onSuccess: () => {
          toast({ tone: 'success', title: COPY.datesSaved, text: mission.title })
          onClose()
        },
      },
    )
  }
  return (
    <Dialog label={COPY.datesTitle(mission.title)} onClose={onClose} className="max-w-[32rem]">
      <form noValidate onSubmit={submit} className="flex flex-col gap-5 px-6 pt-8 pb-6 md:px-8">
        <div className="flex flex-col gap-2">
          <h2 className="pr-12 type-h2-m text-text md:type-h2">{mission.title}</h2>
          <p className="text-text-soft type-body">{COPY.datesText}</p>
        </div>
        {update.isError && <FormAlert>{missionErrorMessage(update.error)}</FormAlert>}
        <div className="grid gap-4 sm:grid-cols-2">
          <TextField
            label={COPY.from}
            type="date"
            value={from}
            onChange={(e) => setFrom(e.target.value)}
          />
          <TextField
            label={COPY.to}
            type="date"
            value={to}
            onChange={(e) => setTo(e.target.value)}
            error={ok ? undefined : COPY.toBeforeFrom}
          />
        </div>
        <div className="flex flex-wrap items-center justify-end gap-3">
          <SecondaryButton onClick={onClose} className="w-36">
            {COPY.cancel}
          </SecondaryButton>
          <GoldButton
            type="submit"
            disabled={!ok || !changed}
            busy={update.isPending}
            className="w-36"
          >
            {COPY.save}
          </GoldButton>
        </div>
      </form>
    </Dialog>
  )
}
