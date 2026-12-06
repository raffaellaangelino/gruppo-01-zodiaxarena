import { useState, type FormEvent } from 'react'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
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
import { BACKOFFICE_COPY, missionErrorMessage } from '@/features/backoffice/messages'
import {
  PERIOD_LABELS,
  TYPE_LABELS,
  TYPE_PARAMETER,
  suggestedCode,
  suggestedTitle,
} from '@/features/backoffice/missionText'
import { useBackofficeMissionActions } from '@/features/backoffice/queries'

const COPY = BACKOFFICE_COPY.missions

const options = <T extends string>(labels: Record<T, string>) =>
  (Object.keys(labels) as T[]).map((value) => ({ value, label: labels[value] }))

const positive = (v: string) => {
  const n = Number(v)
  return Number.isInteger(n) && n > 0 ? n : null
}

/**
 * Nuova missione, in una finestra. I campi seguono il tipo: «entro N round» chiede i round, «con
 * PV rimasti» i PV, «con un elemento» l'elemento; gli altri nessun parametro (come vuole il
 * backend). Titolo e codice si compilano da soli finché l'admin non li cambia. La finestra dice
 * subito che tipo, obiettivo e ricompensa poi non cambiano.
 */
export function NewMissionDialog({
  missions,
  onClose,
}: {
  missions: BackofficeMission[]
  onClose: () => void
}) {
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
  const [validFrom, setValidFrom] = useState('')
  const [validTo, setValidTo] = useState('')
  const [active, setActive] = useState(true)
  const [touched, setTouched] = useState(false)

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
  const datesOk = !validFrom || !validTo || validTo >= validFrom
  const complete =
    period !== '' &&
    type !== '' &&
    params.target > 0 &&
    parameterOk &&
    Number.isInteger(rewardValue) &&
    rewardValue >= 0 &&
    shownTitle.trim() !== '' &&
    /^[A-Z0-9_]+$/.test(shownCode) &&
    datesOk

  const submit = (event: FormEvent) => {
    event.preventDefault()
    setTouched(true)
    if (!complete || !period || !type) return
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
      active,
      validFrom: validFrom || null,
      validTo: validTo || null,
      sortOrder: order,
    }
    create.mutate(input, {
      onSuccess: (saved) => {
        toast({ tone: 'success', title: COPY.created, text: saved.title })
        onClose()
      },
    })
  }

  return (
    <Dialog label={COPY.newTitle} onClose={onClose} className="max-w-[44rem]">
      <form noValidate onSubmit={submit} className="flex flex-col gap-5 px-6 pt-8 pb-6 md:px-8">
        <div className="flex flex-col gap-2">
          <h2 className="pr-12 type-h2-m text-text md:type-h2">{COPY.newTitle}</h2>
          <p className="text-text-soft type-body">{COPY.newText}</p>
        </div>
        {create.isError && <FormAlert>{missionErrorMessage(create.error)}</FormAlert>}
        {touched && !complete && <p className="text-danger-soft type-meta">{COPY.required}</p>}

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
          <TextField
            label={COPY.reward}
            type="number"
            min={0}
            inputMode="numeric"
            value={reward}
            onChange={(e) => setReward(e.target.value)}
          />
        </div>

        <TextField
          label={COPY.missionTitle}
          value={shownTitle}
          maxLength={255}
          onChange={(e) => setTitle(e.target.value)}
          hint={COPY.titleHint}
        />
        <div className="grid gap-x-5 gap-y-5 md:grid-cols-[minmax(0,1fr)_10rem_10rem]">
          <TextField
            label={COPY.code}
            value={shownCode}
            maxLength={64}
            onChange={(e) => setCode(e.target.value.toUpperCase().replace(/\s/g, '_'))}
            hint={COPY.codeHint}
            spellCheck={false}
          />
          <TextField
            label={COPY.from}
            type="date"
            value={validFrom}
            onChange={(e) => setValidFrom(e.target.value)}
          />
          <TextField
            label={COPY.to}
            type="date"
            value={validTo}
            onChange={(e) => setValidTo(e.target.value)}
            error={datesOk ? undefined : COPY.toBeforeFrom}
          />
        </div>
        <Switch checked={active} onChange={setActive}>
          {COPY.startActive}
        </Switch>

        <div className="flex flex-wrap items-center justify-end gap-3">
          <SecondaryButton onClick={onClose} className="w-36">
            {COPY.cancel}
          </SecondaryButton>
          <GoldButton type="submit" busy={create.isPending} className="w-56">
            {COPY.create}
          </GoldButton>
        </div>
      </form>
    </Dialog>
  )
}
