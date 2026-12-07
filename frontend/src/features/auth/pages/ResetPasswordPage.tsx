import { useState, type FormEvent } from 'react'
import { useSearchParams } from 'react-router'
import { PATHS } from '@/app/paths'
import { PageMeta } from '@/app/seo'
import { AuthLayout } from '@/components/layout/AuthLayout'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton, GoldLink } from '@/components/ui/GoldButton'
import { PasswordField } from '@/components/ui/PasswordField'
import { confirmPasswordReset } from '@/features/auth/api'
import { RESET_COPY as COPY } from '@/features/auth/messages'
import { useAuth } from '@/features/auth/useAuth'
import { PASSWORD_RULES, passwordProblem } from '@/features/registration/messages'
import { checkPassword, isPasswordValid } from '@/features/registration/validation'
import { ApiError } from '@/lib/http'

type Stage = 'form' | 'done' | 'invalid'

/**
 * Password nuova (S02, riga dell'accesso): si apre dal link dell'email
 * (`/reset-password?token=…`). Stessa password della registrazione, con le stesse regole sotto
 * il campo. Dopo il cambio il backend chiude tutte le sessioni: la pagina lo dice e porta ad
 * Accedi (se questa scheda aveva una sessione, la chiude anche lei). Link scaduto, già usato o
 * senza token: lo dice e propone di chiederne un altro.
 *
 * Funziona anche da collegati: il link arriva per email e si apre dove capita.
 */
export function ResetPasswordPage() {
  const token = useSearchParams()[0].get('token') ?? ''
  const { isAuthenticated, logout } = useAuth()
  const [stage, setStage] = useState<Stage>(token ? 'form' : 'invalid')
  const [password, setPassword] = useState('')
  const [touched, setTouched] = useState(false)
  const [saving, setSaving] = useState(false)
  const [failure, setFailure] = useState<'network' | 'server' | null>(null)

  const check = checkPassword(password)
  const valid = isPasswordValid(check)

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!valid || saving) return
    setSaving(true)
    setFailure(null)
    try {
      await confirmPasswordReset(token, password)
      // Le sessioni sono chiuse sul server: anche quella di questa scheda, se c'era
      if (isAuthenticated) logout()
      setStage('done')
    } catch (error) {
      if (error instanceof ApiError && error.code === 'RESET_TOKEN_INVALID') setStage('invalid')
      else setFailure(error instanceof ApiError && error.isNetworkError ? 'network' : 'server')
    } finally {
      setSaving(false)
    }
  }

  const page = {
    form: (
      <div className="flex flex-col gap-5">
        <header className="flex flex-col gap-2">
          <h1 className="text-text type-h1-m md:type-h1">{COPY.newTitle}</h1>
          <p className="text-text-soft type-body">{COPY.newText}</p>
        </header>
        <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-5">
          {failure && <FormAlert>{COPY[failure]}</FormAlert>}
          <PasswordField
            label={COPY.newLabel}
            autoComplete="new-password"
            required
            value={password}
            onChange={(e) => {
              setPassword(e.target.value)
              setFailure(null)
            }}
            onBlur={() => setTouched(true)}
            hint={PASSWORD_RULES}
            error={touched && password && !valid ? passwordProblem(check) : undefined}
            valid={valid}
          />
          <GoldButton
            hero
            size="l"
            type="submit"
            disabled={!valid}
            busy={saving}
            className="mt-2 w-full"
          >
            {saving ? COPY.saving : COPY.save}
          </GoldButton>
        </form>
      </div>
    ),
    done: (
      <div className="flex flex-col gap-5">
        <header className="flex flex-col gap-2">
          <h1 className="text-text type-h1-m md:type-h1">{COPY.doneTitle}</h1>
          <p className="text-text-soft type-body">{COPY.doneText}</p>
        </header>
        <GoldLink hero size="l" to={PATHS.login} className="w-full">
          {COPY.login}
        </GoldLink>
      </div>
    ),
    invalid: (
      <div className="flex flex-col gap-5">
        <header className="flex flex-col gap-2">
          <h1 className="text-text type-h1-m md:type-h1">{COPY.invalidTitle}</h1>
          <p className="text-text-soft type-body">{COPY.invalidText}</p>
        </header>
        <GoldLink hero size="l" to={PATHS.forgotPassword} className="w-full">
          {COPY.askAgain}
        </GoldLink>
      </div>
    ),
  }[stage]

  return (
    <AuthLayout>
      <title>Password nuova · Zodiax Arena</title>
      <PageMeta noindex />
      {page}
    </AuthLayout>
  )
}
