import { PATHS } from '@/app/paths'
import { PAGE_DESCRIPTIONS } from '@/app/pageDescriptions'
import { PageMeta } from '@/app/seo'
import { AuthLayout } from '@/components/layout/AuthLayout'
import { AuthSwitchLink } from '@/features/auth/components/AuthSwitchLink'
import { LoginForm } from '@/features/auth/components/LoginForm'

/** Pagina d'accesso (S02, tavole Accedi e Accedi-Errore), con "Password dimenticata?". */
export function LoginPage() {
  return (
    <AuthLayout>
      <title>Accedi · Zodiax Arena</title>
      <PageMeta description={PAGE_DESCRIPTIONS.login} />
      <div className="flex flex-col gap-5">
        <header className="flex flex-col gap-2">
          <h1 className="text-text type-h1-m md:type-h1">Bentornato</h1>
          <p className="text-text-soft type-body">Il tuo cielo ti aspetta.</p>
        </header>
        <LoginForm />
        <AuthSwitchLink question="Non hai un account?" label="Registrati" to={PATHS.register} />
      </div>
    </AuthLayout>
  )
}
