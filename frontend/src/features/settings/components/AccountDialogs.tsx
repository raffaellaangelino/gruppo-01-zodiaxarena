import { useState, type FormEvent, type ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { PasswordField } from '@/components/ui/PasswordField'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { TextField } from '@/components/ui/TextField'
import { changeEmail, changePassword } from '@/features/auth/api'
import { useAuth } from '@/features/auth/useAuth'
import { changeNickname } from '@/features/player/api'
import { playerSummaryQuery } from '@/features/player/queries'
import {
  EMAIL_MESSAGES,
  NICKNAME_MESSAGES,
  PASSWORD_RULES,
  passwordProblem,
} from '@/features/registration/messages'
import { useNicknameCheck } from '@/features/registration/hooks/useNicknameCheck'
import {
  checkPassword,
  isNicknameFormatValid,
  isPasswordValid,
} from '@/features/registration/validation'
import { SETTINGS_COPY as COPY } from '@/features/settings/messages'
import { ApiError } from '@/lib/http'
import { isEmail } from '@/lib/validation'

/** Errore di rete o del server, sopra i campi (quelli dei campi vanno sotto il campo). */
type Failure = 'network' | 'server'

const failureOf = (error: unknown): Failure =>
  error instanceof ApiError && error.isNetworkError ? 'network' : 'server'

/**
 * Lo scheletro delle finestre dell'account: titolo, una riga di spiegazione, i campi, poi
 * Annulla e il pulsante d'oro. Stessa forma della conferma di Amici.
 */
function AccountDialog({
  title,
  text,
  failure,
  submitLabel,
  canSubmit,
  busy,
  onSubmit,
  onClose,
  children,
}: {
  title: string
  text: string
  failure: Failure | null
  submitLabel: string
  canSubmit: boolean
  busy: boolean
  onSubmit: () => void
  onClose: () => void
  children: ReactNode
}) {
  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (canSubmit && !busy) onSubmit()
  }
  return (
    <Dialog sheet label={title} onClose={onClose} className="max-w-[32rem]">
      <form
        noValidate
        onSubmit={handleSubmit}
        className="flex flex-col gap-5 px-6 pt-8 pb-6 md:px-8"
      >
        <div className="flex flex-col gap-2">
          <h2 className="pr-12 type-h2-m text-text md:type-h2">{title}</h2>
          <p className="text-text-soft type-body">{text}</p>
        </div>
        {failure && <FormAlert>{COPY[failure]}</FormAlert>}
        {children}
        <div className="flex flex-wrap items-center justify-end gap-3 max-sm:flex-nowrap max-sm:[&>*]:min-w-0 max-sm:[&>*]:flex-1">
          <SecondaryButton type="button" onClick={onClose} className="w-36">
            {COPY.cancel}
          </SecondaryButton>
          <GoldButton type="submit" disabled={!canSubmit} busy={busy} className="w-44">
            {submitLabel}
          </GoldButton>
        </div>
      </form>
    </Dialog>
  )
}

/**
 * Cambio dell'email: la nuova e la password attuale. Il backend dà un token nuovo a questa
 * sessione e chiude le altre: l'avviso lo dice.
 */
export function EmailDialog({ current, onClose }: { current: string; onClose: () => void }) {
  const toast = useToast()
  const { replaceToken } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [touched, setTouched] = useState(false)
  const [taken, setTaken] = useState(false)
  const [wrongPassword, setWrongPassword] = useState(false)
  const [failure, setFailure] = useState<Failure | null>(null)
  const [busy, setBusy] = useState(false)

  const trimmed = email.trim()
  const same = trimmed.toLowerCase() === current.toLowerCase()
  const valid = isEmail(trimmed) && !same
  const emailError = taken
    ? EMAIL_MESSAGES.taken
    : touched && trimmed && !isEmail(trimmed)
      ? EMAIL_MESSAGES.invalid
      : touched && same
        ? COPY.sameEmail
        : undefined

  const submit = async () => {
    setBusy(true)
    setFailure(null)
    try {
      replaceToken(await changeEmail(trimmed, password))
      toast({ tone: 'success', title: COPY.emailChanged, text: COPY.othersSignedOut })
      onClose()
    } catch (error) {
      if (error instanceof ApiError && error.code === 'EMAIL_TAKEN') setTaken(true)
      else if (error instanceof ApiError && error.code === 'WRONG_PASSWORD') setWrongPassword(true)
      else setFailure(failureOf(error))
    } finally {
      setBusy(false)
    }
  }

  return (
    <AccountDialog
      title={COPY.emailTitle}
      text={COPY.emailText}
      failure={failure}
      submitLabel={COPY.save}
      canSubmit={valid && password !== '' && !taken && !wrongPassword}
      busy={busy}
      onSubmit={() => void submit()}
      onClose={onClose}
    >
      <TextField
        label={COPY.newEmail}
        type="email"
        inputMode="email"
        autoComplete="email"
        autoCapitalize="none"
        spellCheck={false}
        required
        value={email}
        onChange={(e) => {
          setEmail(e.target.value)
          setTaken(false)
          setFailure(null)
        }}
        onBlur={() => setTouched(true)}
        error={emailError}
      />
      <PasswordField
        label={COPY.currentPassword}
        autoComplete="current-password"
        required
        value={password}
        onChange={(e) => {
          setPassword(e.target.value)
          setWrongPassword(false)
          setFailure(null)
        }}
        error={wrongPassword ? COPY.wrongPassword : undefined}
      />
    </AccountDialog>
  )
}

/** Cambio della password: l'attuale e la nuova, con le regole della registrazione. */
export function PasswordDialog({ onClose }: { onClose: () => void }) {
  const toast = useToast()
  const { replaceToken } = useAuth()
  const [current, setCurrent] = useState('')
  const [next, setNext] = useState('')
  const [touched, setTouched] = useState(false)
  const [wrongPassword, setWrongPassword] = useState(false)
  const [failure, setFailure] = useState<Failure | null>(null)
  const [busy, setBusy] = useState(false)

  const check = checkPassword(next)
  const valid = isPasswordValid(check)

  const submit = async () => {
    setBusy(true)
    setFailure(null)
    try {
      replaceToken(await changePassword(current, next))
      toast({ tone: 'success', title: COPY.passwordChanged, text: COPY.othersSignedOut })
      onClose()
    } catch (error) {
      if (error instanceof ApiError && error.code === 'WRONG_PASSWORD') setWrongPassword(true)
      else setFailure(failureOf(error))
    } finally {
      setBusy(false)
    }
  }

  return (
    <AccountDialog
      title={COPY.passwordTitle}
      text={COPY.passwordText}
      failure={failure}
      submitLabel={COPY.save}
      canSubmit={current !== '' && valid && !wrongPassword}
      busy={busy}
      onSubmit={() => void submit()}
      onClose={onClose}
    >
      <PasswordField
        label={COPY.currentPassword}
        autoComplete="current-password"
        required
        value={current}
        onChange={(e) => {
          setCurrent(e.target.value)
          setWrongPassword(false)
          setFailure(null)
        }}
        error={wrongPassword ? COPY.wrongPassword : undefined}
      />
      <PasswordField
        label={COPY.newPassword}
        autoComplete="new-password"
        required
        value={next}
        onChange={(e) => {
          setNext(e.target.value)
          setFailure(null)
        }}
        onBlur={() => setTouched(true)}
        hint={PASSWORD_RULES}
        error={touched && next && !valid ? passwordProblem(check) : undefined}
        valid={valid}
      />
    </AccountDialog>
  )
}

/**
 * Cambio del nickname, con il controllo di disponibilità mentre si scrive come nella
 * registrazione. Cambiare solo maiuscole e minuscole del proprio è permesso (non si controlla).
 */
export function NicknameDialog({ current, onClose }: { current: string; onClose: () => void }) {
  const toast = useToast()
  const queryClient = useQueryClient()
  const [nickname, setNickname] = useState(current)
  const [touched, setTouched] = useState(false)
  const [serverTaken, setServerTaken] = useState(false)
  const [failure, setFailure] = useState<Failure | null>(null)
  const [busy, setBusy] = useState(false)

  const trimmed = nickname.trim()
  const formatValid = isNicknameFormatValid(trimmed)
  const unchanged = trimmed === current
  const onlyCase = !unchanged && trimmed.toLowerCase() === current.toLowerCase()
  // Il proprio nickname risulterebbe "già usato": per un cambio di maiuscole non si chiede
  const status = useNicknameCheck(onlyCase || unchanged ? '' : trimmed)
  const taken = serverTaken || status === 'taken'
  const formatError = trimmed && !formatValid && touched ? NICKNAME_MESSAGES.format : undefined
  const error = taken ? NICKNAME_MESSAGES.taken(trimmed) : formatError
  const hint =
    onlyCase || unchanged
      ? undefined
      : status === 'checking'
        ? NICKNAME_MESSAGES.checking
        : status === 'available'
          ? NICKNAME_MESSAGES.available
          : undefined
  const canSubmit =
    formatValid &&
    !unchanged &&
    !taken &&
    (onlyCase || status === 'available' || status === 'unknown')

  const submit = async () => {
    setBusy(true)
    setFailure(null)
    try {
      const summary = await changeNickname(trimmed)
      queryClient.setQueryData(playerSummaryQuery.queryKey, summary)
      toast({ tone: 'success', title: COPY.nicknameChanged(summary.nickname) })
      onClose()
    } catch (error) {
      if (error instanceof ApiError && error.code === 'NICKNAME_TAKEN') setServerTaken(true)
      else setFailure(failureOf(error))
    } finally {
      setBusy(false)
    }
  }

  return (
    <AccountDialog
      title={COPY.nicknameTitle}
      text={COPY.nicknameText}
      failure={failure}
      submitLabel={COPY.save}
      canSubmit={canSubmit}
      busy={busy}
      onSubmit={() => void submit()}
      onClose={onClose}
    >
      <TextField
        label={COPY.newNickname}
        autoComplete="username"
        autoCapitalize="none"
        spellCheck={false}
        maxLength={32}
        required
        value={nickname}
        onChange={(e) => {
          setNickname(e.target.value)
          setServerTaken(false)
          setFailure(null)
        }}
        onBlur={() => setTouched(true)}
        error={error}
        hint={error ? undefined : hint}
        valid={status === 'available' || onlyCase}
      />
    </AccountDialog>
  )
}
