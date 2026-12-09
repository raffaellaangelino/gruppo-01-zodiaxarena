import { useEffect, useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router'
import { PATHS } from '@/app/paths'
import { PageMeta } from '@/app/seo'
import { AuthLayout } from '@/components/layout/AuthLayout'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { TextField } from '@/components/ui/TextField'
import { useToast } from '@/components/overlay/toast'
import { requestPasswordReset } from '@/features/auth/api'
import { AuthSwitchLink } from '@/features/auth/components/AuthSwitchLink'
import { RESET_COPY as COPY } from '@/features/auth/messages'
import { EMAIL_MESSAGES } from '@/features/registration/messages'
import { ApiError } from '@/lib/http'
import { isEmail } from '@/lib/validation'

/** Secondi prima di poter rimandare il link: niente raffiche di email per un doppio clic. */
const RESEND_AFTER_S = 60

/**
 * Password dimenticata (S02, riga dell'accesso): l'email dell'account e "Mandami il link". Dopo
 * l'invio la pagina dice sempre la stessa cosa, che l'email sia di un account o no: il backend
 * non lo rivela e nemmeno noi. Si può rimandare il link dopo un minuto. Se in Accedi l'email era
 * già scritta, arriva già compilata.
 */
export function ForgotPasswordPage() {
  const toast = useToast()
  const prefilled = (useLocation().state as { email?: string } | null)?.email ?? ''
  const [email, setEmail] = useState(prefilled)
  const [touched, setTouched] = useState(false)
  const [sending, setSending] = useState(false)
  const [failure, setFailure] = useState<'network' | 'tooMany' | 'server' | null>(null)
  const [sentTo, setSentTo] = useState<string | null>(null)
  const [wait, setWait] = useState(0)

  useEffect(() => {
    if (wait <= 0) return
    const timer = window.setTimeout(() => setWait((w) => w - 1), 1000)
    return () => window.clearTimeout(timer)
  }, [wait])

  const trimmed = email.trim()
  const valid = isEmail(trimmed)

  const send = async (to: string) => {
    setSending(true)
    setFailure(null)
    try {
      await requestPasswordReset(to)
      if (sentTo) toast({ tone: 'success', title: COPY.resent })
      setSentTo(to)
      setWait(RESEND_AFTER_S)
    } catch (error) {
      // 429: il backend limita le richieste per indirizzo (5 ogni 15 minuti)
      setFailure(
        error instanceof ApiError && error.isNetworkError
          ? 'network'
          : error instanceof ApiError && error.status === 429
            ? 'tooMany'
            : 'server',
      )
    } finally {
      setSending(false)
    }
  }

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (valid && !sending) void send(trimmed)
  }

  return (
    <AuthLayout>
      <title>Password dimenticata · Zodiax Arena</title>
      <PageMeta noindex />
      {sentTo ? (
        <div className="flex flex-col gap-5">
          <header className="flex flex-col gap-2">
            <h1 className="text-text type-h1-m md:type-h1">{COPY.sentTitle}</h1>
            <p className="text-text-soft type-body">{COPY.sentText(sentTo)}</p>
            <p className="text-text-muted type-meta">{COPY.sentHint}</p>
          </header>
          {failure && <FormAlert>{COPY[failure]}</FormAlert>}
          <SecondaryButton
            onClick={() => void send(sentTo)}
            disabled={wait > 0 || sending}
            className="w-full"
          >
            {wait > 0 ? COPY.resendIn(wait) : COPY.resend}
          </SecondaryButton>
          <Link
            to={PATHS.login}
            className="hit-area relative self-center text-gold-bright no-underline type-meta-strong hover:underline"
          >
            {COPY.backToLogin}
          </Link>
        </div>
      ) : (
        <div className="flex flex-col gap-5">
          <header className="flex flex-col gap-2">
            <h1 className="text-text type-h1-m md:type-h1">{COPY.forgotTitle}</h1>
            <p className="text-text-soft type-body">{COPY.forgotText}</p>
          </header>
          <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-5">
            {failure && <FormAlert>{COPY[failure]}</FormAlert>}
            <TextField
              label="Email"
              type="email"
              inputMode="email"
              autoComplete="email"
              autoCapitalize="none"
              spellCheck={false}
              required
              value={email}
              onChange={(e) => {
                setEmail(e.target.value)
                setFailure(null)
              }}
              onBlur={() => setTouched(true)}
              error={touched && trimmed !== '' && !valid ? EMAIL_MESSAGES.invalid : undefined}
            />
            <GoldButton
              hero
              size="l"
              type="submit"
              disabled={!valid}
              busy={sending}
              className="mt-2 w-full"
            >
              {sending ? COPY.sending : COPY.send}
            </GoldButton>
          </form>
          <AuthSwitchLink question={COPY.remembered} label={COPY.login} to={PATHS.login} />
        </div>
      )}
    </AuthLayout>
  )
}
