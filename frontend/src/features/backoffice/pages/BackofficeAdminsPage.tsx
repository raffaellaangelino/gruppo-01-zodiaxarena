import { useState, type FormEvent } from 'react'
import { useMutation } from '@tanstack/react-query'
import { TilePanel } from '@/components/panels/TilePanel'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { PasswordField } from '@/components/ui/PasswordField'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { TextField } from '@/components/ui/TextField'
import type { GodCode } from '@/domain/game'
import { GOD_LABELS } from '@/domain/labels'
import { createAdminUser, type AdminUserCreated } from '@/features/backoffice/api'
import { BACKOFFICE_COPY } from '@/features/backoffice/messages'
import { BirthDateFields } from '@/features/registration/components/BirthDateFields'
import { useNicknameCheck } from '@/features/registration/hooks/useNicknameCheck'
import {
  BIRTH_DATE_MESSAGES,
  EMAIL_MESSAGES,
  NICKNAME_MESSAGES,
  PASSWORD_RULES,
  passwordProblem,
} from '@/features/registration/messages'
import type { BirthDateValues } from '@/features/registration/types'
import {
  checkPassword,
  isEmailValid,
  isNicknameFormatValid,
  isPasswordValid,
  toBirthDate,
} from '@/features/registration/validation'
import { ApiError } from '@/lib/http'

const COPY = BACKOFFICE_COPY.admins

/**
 * Backoffice · Nuovo amministratore (`POST /api/backoffice/admin-users`). Nessuna tavola: un modulo
 * con gli stessi campi e controlli della registrazione (email, nickname con il controllo «libero»,
 * password con le sue regole, data di nascita), e dopo il riepilogo di chi è stato creato. Il backend
 * non ha un elenco degli amministratori: la pagina crea e basta.
 */
export function BackofficeAdminsPage() {
  const [created, setCreated] = useState<AdminUserCreated | null>(null)
  const [round, setRound] = useState(0)
  return (
    <main className="mx-auto flex w-full max-w-[48rem] flex-col px-4 pt-5 pb-10 md:pt-[calc(var(--shell-top)+1.5rem)]">
      <title>{`${COPY.title} · Backoffice · Zodiax Arena`}</title>
      <h1 className="text-text type-h1-m xl:type-h1">{COPY.title}</h1>
      <p className="mt-2 text-text-soft type-body">{COPY.text}</p>
      <p className="mt-1 flex items-start gap-2 text-text-muted type-meta">
        <Icon name="info" size={16} className="mt-0.5 shrink-0 text-gold" />
        {COPY.note}
      </p>
      {created ? (
        <TilePanel className="mt-6">
          <div className="flex flex-col items-start gap-3 px-6 py-6">
            <output className="flex items-center gap-2 text-success type-body-strong">
              <Icon name="conferma" size={18} />
              {COPY.created}
            </output>
            <p className="text-text type-body">
              {COPY.createdText(created.nickName, created.email)}
            </p>
            {created.proposedFaction && created.proposedFaction in GOD_LABELS && (
              <p className="text-text-soft type-meta">
                {COPY.faction(GOD_LABELS[created.proposedFaction as GodCode].name)}
              </p>
            )}
            <SecondaryButton
              onClick={() => {
                setCreated(null)
                setRound((r) => r + 1)
              }}
              className="mt-2 w-96 max-w-full"
            >
              {COPY.another}
            </SecondaryButton>
          </div>
        </TilePanel>
      ) : (
        // La chiave svuota il modulo per un nuovo amministratore
        <AdminForm key={round} onCreated={setCreated} />
      )}
    </main>
  )
}

function AdminForm({ onCreated }: { onCreated: (admin: AdminUserCreated) => void }) {
  const [email, setEmail] = useState('')
  const [nickname, setNickname] = useState('')
  const [password, setPassword] = useState('')
  const [birth, setBirth] = useState<BirthDateValues>({ day: '', month: '', year: '' })
  const [touched, setTouched] = useState(false)
  const [taken, setTaken] = useState<{ email?: string; nickname?: string }>({})
  const create = useMutation({ mutationFn: createAdminUser })

  const trimmedEmail = email.trim()
  const trimmedNick = nickname.trim()
  const nickFormat = isNicknameFormatValid(trimmedNick)
  const status = useNicknameCheck(nickFormat ? trimmedNick : '')
  const check = checkPassword(password)
  const passwordOk = isPasswordValid(check)
  const date = toBirthDate(birth)

  const emailError =
    taken.email === trimmedEmail.toLowerCase()
      ? EMAIL_MESSAGES.taken
      : touched && !isEmailValid(trimmedEmail)
        ? EMAIL_MESSAGES.invalid
        : undefined
  const nickTaken = status === 'taken' || taken.nickname === trimmedNick.toLowerCase()
  const nickError = nickTaken
    ? NICKNAME_MESSAGES.taken(trimmedNick)
    : (touched || trimmedNick) && !nickFormat
      ? NICKNAME_MESSAGES.format
      : undefined
  const nickHint =
    status === 'checking'
      ? NICKNAME_MESSAGES.checking
      : status === 'available'
        ? NICKNAME_MESSAGES.available
        : status === 'unknown'
          ? NICKNAME_MESSAGES.unknown
          : NICKNAME_MESSAGES.format
  const passwordError = touched && password && !passwordOk ? passwordProblem(check) : undefined
  const dateError =
    touched && 'problem' in date
      ? date.problem === 'future'
        ? BIRTH_DATE_MESSAGES.future
        : 'Scegli giorno, mese e anno.'
      : undefined

  const ready =
    isEmailValid(trimmedEmail) && nickFormat && !nickTaken && passwordOk && 'date' in date

  const failure =
    create.error instanceof ApiError &&
    create.error.code !== 'EMAIL_TAKEN' &&
    create.error.code !== 'NICKNAME_TAKEN'
      ? create.error.isNetworkError
        ? COPY.network
        : create.error.status === 400
          ? COPY.invalid
          : COPY.server
      : create.isError && !(create.error instanceof ApiError)
        ? COPY.server
        : null

  const submit = (event: FormEvent) => {
    event.preventDefault()
    setTouched(true)
    if (!ready || !('date' in date)) return
    create.mutate(
      { email: trimmedEmail, password, nickName: trimmedNick, birthDate: date.date },
      {
        onSuccess: onCreated,
        onError: (error) => {
          if (error instanceof ApiError && error.code === 'EMAIL_TAKEN')
            setTaken((t) => ({ ...t, email: trimmedEmail.toLowerCase() }))
          if (error instanceof ApiError && error.code === 'NICKNAME_TAKEN')
            setTaken((t) => ({ ...t, nickname: trimmedNick.toLowerCase() }))
        },
      },
    )
  }

  return (
    <TilePanel className="mt-6">
      <form noValidate onSubmit={submit} className="flex flex-col gap-5 px-4 py-6 md:px-6">
        {failure && <FormAlert>{failure}</FormAlert>}
        <TextField
          label={COPY.email}
          type="email"
          autoComplete="off"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          error={emailError}
        />
        <TextField
          label={COPY.nickname}
          autoComplete="off"
          value={nickname}
          maxLength={16}
          onChange={(e) => setNickname(e.target.value)}
          error={nickError}
          hint={nickError ? undefined : nickHint}
          valid={status === 'available' && !nickTaken}
        />
        <PasswordField
          label={COPY.password}
          autoComplete="new-password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          error={passwordError}
          hint={`${PASSWORD_RULES}. ${COPY.passwordHint}`}
          valid={passwordOk}
        />
        <BirthDateFields
          value={birth}
          onChange={(part, value) => setBirth((b) => ({ ...b, [part]: value }))}
          error={dateError}
          hint={COPY.birthHint}
        />
        <div className="flex justify-end">
          <GoldButton type="submit" busy={create.isPending} className="w-72">
            {COPY.create}
          </GoldButton>
        </div>
      </form>
    </TilePanel>
  )
}
