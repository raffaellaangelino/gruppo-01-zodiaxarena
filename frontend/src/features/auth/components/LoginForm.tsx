import { Link } from 'react-router'
import { PATHS } from '@/app/paths'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { PasswordField } from '@/components/ui/PasswordField'
import { TextField } from '@/components/ui/TextField'
import { useLoginForm } from '@/features/auth/hooks/useLoginForm'
import { LOGIN_FAILURE_MESSAGES, RESET_COPY } from '@/features/auth/messages'

/**
 * Modulo d'accesso (tavole Accedi e Accedi-Errore): errore generico sopra i campi,
 * email, password con "Mostra" e, sotto a destra, "Password dimenticata?" (porta con sé l'email
 * già scritta), pulsante eroico subito sotto i campi.
 * La logica è in {@link useLoginForm}; qui c'è solo la grafica.
 */
export function LoginForm() {
  const { fieldProps, handleSubmit, isValid, submitting, failure, passwordRef } = useLoginForm()

  return (
    <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-5">
      {failure && <FormAlert>{LOGIN_FAILURE_MESSAGES[failure]}</FormAlert>}

      <TextField
        label="Email"
        type="email"
        inputMode="email"
        autoComplete="email"
        autoCapitalize="none"
        spellCheck={false}
        required
        {...fieldProps('email')}
      />
      <PasswordField
        label="Password"
        autoComplete="current-password"
        required
        inputRef={passwordRef}
        {...fieldProps('password')}
      />
      <Link
        to={PATHS.forgotPassword}
        state={{ email: fieldProps('email').value.trim() }}
        className="hit-area relative -mt-2 self-end text-gold-bright no-underline type-meta-strong hover:underline"
      >
        {RESET_COPY.forgotLink}
      </Link>

      <GoldButton
        hero
        size="l"
        type="submit"
        disabled={!isValid}
        busy={submitting}
        className="mt-2 w-full"
      >
        {submitting ? 'Accesso…' : 'Accedi'}
      </GoldButton>
    </form>
  )
}
