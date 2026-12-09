import { useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import { PATHS, backofficeMissionPath } from '@/app/paths'
import { useToast } from '@/components/overlay/toast'
import { TilePanel } from '@/components/panels/TilePanel'
import { CreditAmount } from '@/components/ui/CreditAmount'
import { SelectField } from '@/components/ui/SelectField'
import { Switch } from '@/components/ui/Switch'
import { TextField } from '@/components/ui/TextField'
import type { Element } from '@/domain/game'
import { ELEMENT_LABELS } from '@/domain/labels'
import type {
  BackofficeMission,
  BackofficeMissionInput,
  MissionPeriod,
  MissionType,
} from '@/features/backoffice/api'
import {
  AdminHeader,
  AsideTitle,
  EditPage,
  FormSection,
  LockedField,
  SaveBar,
  StatusBadge,
} from '@/features/backoffice/components/AdminLayout'
import { useUnsavedChanges } from '@/features/backoffice/components/unsavedGuardContext'
import { BACKOFFICE_COPY, missionErrorMessage } from '@/features/backoffice/messages'
import {
  PERIOD_LABELS,
  TYPE_LABELS,
  TYPE_PARAMETER,
  missionParameterText,
  suggestedCode,
  suggestedTitle,
} from '@/features/backoffice/missionText'
import { useBackofficeMissionActions, useBackofficeMissions } from '@/features/backoffice/queries'
import { ProgressLine } from '@/features/missions/components/ProgressLine'

const COPY = BACKOFFICE_COPY.missions

const options = <T extends string>(labels: Record<T, string>) =>
  (Object.keys(labels) as T[]).map((value) => ({ value, label: labels[value] }))

const positive = (v: string) => {
  const n = Number(v)
  return Number.isInteger(n) && n > 0 ? n : null
}

/**
 * Backoffice · Missione (schema comune delle pagine di modifica). Sezioni: Cosa la fa avanzare
 * (periodo, tipo, parametro del tipo, obiettivo), Ricompensa e testo (ricompensa, titolo, codice),
 * Disponibilità (attiva, dal, al). Una missione nuova si compila tutta: titolo e codice si propongono
 * da soli finché l'admin non li cambia. Di una missione esistente il backend lascia cambiare solo
 * attiva e date: gli altri campi si vedono, bloccati, con il motivo. A destra la missione come la
 * vedono i giocatori nelle Missioni.
 */
export function BackofficeMissionPage() {
  const { missionId } = useParams()
  const missions = useBackofficeMissions()
  const isNew = missionId === undefined
  const mission = isNew ? null : (missions.find((m) => String(m.id) === missionId) ?? null)
  if (!isNew && !mission)
    return (
      <EditPage
        title={COPY.notFound}
        header={
          <AdminHeader
            crumbs={[{ label: COPY.title, to: PATHS.backofficeMissions }]}
            title={COPY.notFound}
          />
        }
      >
        {null}
      </EditPage>
    )
  return mission ? (
    <MissionEditor key={mission.id} mission={mission} />
  ) : (
    <NewMission missions={missions} />
  )
}

/** Anteprima: la riga delle Missioni del gioco, con il progresso a zero. */
function MissionPreview({
  title,
  target,
  reward,
}: {
  title: string
  target: number
  reward: number
}) {
  return (
    <>
      <AsideTitle>{COPY.preview}</AsideTitle>
      <TilePanel>
        <div className="flex flex-col gap-2 px-5 py-4">
          <span className="text-text type-body-strong">{title || COPY.previewEmpty}</span>
          <span className="grid grid-cols-[minmax(0,1fr)_auto] items-center gap-4">
            <ProgressLine title={title} progress={{ done: 0, total: Math.max(target, 1) }} />
            <CreditAmount amount={reward} size="s" label={false} sign="+" />
          </span>
        </div>
      </TilePanel>
      <p className="text-center text-text-muted type-caption">{COPY.previewNote}</p>
    </>
  )
}

/** Disponibilità: attiva e date. Uguale per una missione nuova e una esistente. */
function Availability({
  active,
  from,
  to,
  onChange,
}: {
  active: boolean
  from: string
  to: string
  onChange: (patch: { active?: boolean; from?: string; to?: string }) => void
}) {
  const datesOk = !from || !to || to >= from
  return (
    <FormSection title={COPY.availability} description={COPY.datesText}>
      <Switch checked={active} onChange={(v) => onChange({ active: v })}>
        {active ? COPY.activeOn : COPY.activeOff}
      </Switch>
      <div className="grid gap-4 sm:grid-cols-2">
        <TextField
          label={COPY.from}
          type="date"
          value={from}
          onChange={(e) => onChange({ from: e.target.value })}
        />
        <TextField
          label={COPY.to}
          type="date"
          value={to}
          onChange={(e) => onChange({ to: e.target.value })}
          error={datesOk ? undefined : COPY.toBeforeFrom}
        />
      </div>
    </FormSection>
  )
}

/** Una missione esistente: si cambiano solo attiva e date. */
function MissionEditor({ mission }: { mission: BackofficeMission }) {
  const toast = useToast()
  const { update } = useBackofficeMissionActions()
  const initial = {
    active: mission.active,
    from: mission.validFrom ?? '',
    to: mission.validTo ?? '',
  }
  const [form, setForm] = useState(initial)
  const changed = JSON.stringify(form) !== JSON.stringify(initial)
  useUnsavedChanges(changed)
  const datesOk = !form.from || !form.to || form.to >= form.from
  const missing = datesOk ? null : COPY.toBeforeFrom
  const parameter = missionParameterText(mission)

  const submit = () => {
    if (missing) return
    update.mutate(
      {
        id: mission.id,
        patch: { active: form.active, validFrom: form.from || null, validTo: form.to || null },
      },
      { onSuccess: () => toast({ tone: 'success', title: COPY.saved, text: mission.title }) },
    )
  }

  return (
    <EditPage
      title={mission.title}
      header={
        <AdminHeader
          crumbs={[{ label: COPY.title, to: PATHS.backofficeMissions }, { label: mission.title }]}
          title={mission.title}
          meta={
            mission.active ? (
              <StatusBadge tone="success">{COPY.active}</StatusBadge>
            ) : (
              <StatusBadge tone="muted">{COPY.inactive}</StatusBadge>
            )
          }
          description={COPY.lockedText}
        />
      }
      aside={
        <MissionPreview title={mission.title} target={mission.target} reward={mission.reward} />
      }
    >
      <FormSection title={COPY.counts} description={COPY.locked}>
        <div className="grid gap-x-5 gap-y-5 md:grid-cols-2">
          <LockedField label={COPY.period} value={PERIOD_LABELS[mission.period]} />
          <LockedField label={COPY.type} value={TYPE_LABELS[mission.type]} />
          {parameter && <LockedField label={COPY.parameter} value={parameter} />}
          <LockedField label={COPY.targetLabel} value={String(mission.target)} />
        </div>
      </FormSection>
      <FormSection title={COPY.rewardAndText} description={COPY.locked}>
        <div className="grid gap-x-5 gap-y-5 md:grid-cols-[10rem_minmax(0,1fr)]">
          <LockedField label={COPY.reward} value={String(mission.reward)} />
          <LockedField label={COPY.missionTitle} value={mission.title} />
        </div>
        <LockedField label={COPY.code} value={mission.code} />
      </FormSection>
      <Availability
        active={form.active}
        from={form.from}
        to={form.to}
        onChange={(patch) => {
          setForm((f) => ({ ...f, ...patch }))
          update.reset()
        }}
      />
      <SaveBar
        visible={changed}
        problem={missing ?? (update.isError ? missionErrorMessage(update.error) : null)}
        saving={update.isPending}
        canSave={changed && missing === null}
        onSave={submit}
        onCancel={() => setForm(initial)}
      />
    </EditPage>
  )
}

/** Una missione nuova: tutti i campi, con titolo e codice proposti. */
function NewMission({ missions }: { missions: BackofficeMission[] }) {
  const navigate = useNavigate()
  const toast = useToast()
  const { create } = useBackofficeMissionActions()
  const [period, setPeriod] = useState<MissionPeriod | ''>('')
  const [type, setType] = useState<MissionType | ''>('')
  const [target, setTarget] = useState('')
  const [reward, setReward] = useState('0')
  const [maxRounds, setMaxRounds] = useState('')
  const [minPv, setMinPv] = useState('')
  const [element, setElement] = useState<Element | ''>('')
  const [title, setTitle] = useState<string | null>(null)
  const [code, setCode] = useState<string | null>(null)
  const [availability, setAvailability] = useState({ active: true, from: '', to: '' })
  const go = useUnsavedChanges(period !== '' || type !== '' || target !== '')

  const parameter = type ? TYPE_PARAMETER[type] : undefined
  const params = {
    target: positive(target) ?? 0,
    maxRounds: parameter === 'maxRounds' ? positive(maxRounds) : null,
    minPv: parameter === 'minPv' ? positive(minPv) : null,
    element: parameter === 'element' && element ? element : null,
  }
  // Titolo e codice proposti finché l'admin non li scrive lui
  const shownTitle = title ?? (type ? suggestedTitle(type, params) : '')
  const shownCode = code ?? (period && type ? suggestedCode(period, type, params.target) : '')
  const order =
    Math.max(0, ...missions.filter((m) => m.period === period).map((m) => m.sortOrder)) + 1
  const rewardValue = Number(reward)
  const parameterOk =
    !parameter ||
    (parameter === 'maxRounds' && params.maxRounds !== null) ||
    (parameter === 'minPv' && params.minPv !== null) ||
    (parameter === 'element' && params.element !== null)
  const { from, to } = availability

  const missing =
    period === '' || type === ''
      ? COPY.missingKind
      : params.target <= 0 || !parameterOk
        ? COPY.missingNumbers
        : !Number.isInteger(rewardValue) || rewardValue < 0
          ? COPY.missingReward
          : shownTitle.trim() === ''
            ? COPY.missingTitle
            : !/^[A-Z0-9_]+$/.test(shownCode)
              ? COPY.missingCode
              : from && to && to < from
                ? COPY.toBeforeFrom
                : null

  const submit = () => {
    if (missing || !period || !type) return
    const input: BackofficeMissionInput = {
      code: shownCode,
      title: shownTitle.trim(),
      period,
      type,
      maxRounds: params.maxRounds,
      minPv: params.minPv,
      element: params.element,
      target: params.target,
      reward: rewardValue,
      active: availability.active,
      validFrom: from || null,
      validTo: to || null,
      sortOrder: order,
    }
    create.mutate(input, {
      onSuccess: (saved) => {
        toast({ tone: 'success', title: COPY.created, text: saved.title })
        navigate(backofficeMissionPath(saved.id), { replace: true })
      },
    })
  }

  return (
    <EditPage
      title={COPY.newTitle}
      header={
        <AdminHeader
          crumbs={[{ label: COPY.title, to: PATHS.backofficeMissions }, { label: COPY.newTitle }]}
          title={COPY.newTitle}
          description={COPY.newText}
        />
      }
      aside={<MissionPreview title={shownTitle} target={params.target} reward={rewardValue || 0} />}
    >
      <FormSection title={COPY.counts} description={COPY.countsText}>
        <div className="grid gap-x-5 gap-y-5 md:grid-cols-2">
          <SelectField
            label={COPY.period}
            placeholder={COPY.choose}
            options={options(PERIOD_LABELS)}
            value={period}
            onValueChange={(v) => setPeriod(v as MissionPeriod)}
          />
          <SelectField
            label={COPY.type}
            placeholder={COPY.choose}
            options={options(TYPE_LABELS)}
            value={type}
            onValueChange={(v) => setType(v as MissionType)}
          />
          <TextField
            label={COPY.targetLabel}
            type="number"
            min={1}
            inputMode="numeric"
            value={target}
            onChange={(e) => setTarget(e.target.value)}
            hint={COPY.targetHint}
          />
          {parameter === 'maxRounds' && (
            <TextField
              label={COPY.maxRounds}
              type="number"
              min={1}
              inputMode="numeric"
              value={maxRounds}
              onChange={(e) => setMaxRounds(e.target.value)}
            />
          )}
          {parameter === 'minPv' && (
            <TextField
              label={COPY.minPv}
              type="number"
              min={1}
              inputMode="numeric"
              value={minPv}
              onChange={(e) => setMinPv(e.target.value)}
            />
          )}
          {parameter === 'element' && (
            <SelectField
              label={COPY.element}
              placeholder={COPY.choose}
              options={options(ELEMENT_LABELS)}
              value={element}
              onValueChange={(v) => setElement(v as Element)}
            />
          )}
        </div>
      </FormSection>

      <FormSection title={COPY.rewardAndText} description={COPY.rewardText}>
        <div className="grid gap-x-5 gap-y-5 md:grid-cols-[10rem_minmax(0,1fr)]">
          <TextField
            label={COPY.reward}
            type="number"
            min={0}
            inputMode="numeric"
            value={reward}
            onChange={(e) => setReward(e.target.value)}
          />
          <TextField
            label={COPY.missionTitle}
            value={shownTitle}
            maxLength={255}
            onChange={(e) => setTitle(e.target.value)}
            hint={COPY.titleHint}
          />
        </div>
        <TextField
          label={COPY.code}
          value={shownCode}
          maxLength={64}
          onChange={(e) => setCode(e.target.value.toUpperCase().replace(/\s/g, '_'))}
          hint={COPY.codeHint}
          spellCheck={false}
        />
      </FormSection>

      <Availability
        active={availability.active}
        from={from}
        to={to}
        onChange={(patch) => setAvailability((a) => ({ ...a, ...patch }))}
      />

      <SaveBar
        visible
        isNew
        problem={missing ?? (create.isError ? missionErrorMessage(create.error) : null)}
        saving={create.isPending}
        canSave={missing === null}
        saveLabel={COPY.create}
        onSave={submit}
        onCancel={() => go(PATHS.backofficeMissions)}
      />
    </EditPage>
  )
}
