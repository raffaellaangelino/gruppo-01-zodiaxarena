import { useState } from 'react'
import { Link } from 'react-router'
import { PATHS } from '@/app/paths'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { LineTitle } from '@/components/ui/LineTitle'
import { useAuth } from '@/features/auth/useAuth'
import { usePlayerSummary } from '@/features/player/queries'
import { SettingsItem } from '@/features/settings/components/SettingsItem'
import { SettingsNavigation } from '@/features/settings/components/SettingsNavigation'
import { SettingsSessionPanel } from '@/features/settings/components/SettingsSessionPanel'
import { getJwtSubject } from '@/lib/jwt'
import './settings.css'

type SettingsSection = 'account' | 'privacy'

/**
 * Account e privacy. Le modifiche che il backend non ha ancora (nome, email, password,
 * eliminazione dell'account) si leggono «In arrivo»: niente pulsanti che non fanno nulla.
 */
export function SettingsPage() {
  const player = usePlayerSummary()
  const { token } = useAuth()
  const email = token ? getJwtSubject(token) : null
  const [activeSection, setActiveSection] = useState<SettingsSection>('account')
  const [sessionMessage, setSessionMessage] = useState('')

  return (
    <main className="settings-page">
      <title>Impostazioni · Zodiax Arena</title>
      <PorticoBackdrop />
      <div className="settings-page__inner">
        <header className="settings-page__header">
          <h1>Impostazioni</h1>
        </header>

        <div className="settings-layout">
          <SettingsNavigation activeSection={activeSection} onSelect={setActiveSection} />

          <div className="settings-content">
            <section id="account" className="settings-section">
              <LineTitle as="h2" textClassName="settings-section__title">
                Account
              </LineTitle>
              <div className="settings-section__items">
                <SettingsItem
                  title="Nome utente"
                  description="Il nome che vedono gli altri giocatori."
                  value={player.nickname}
                  soon
                />
                <SettingsItem
                  title="Email"
                  description="Indirizzo collegato al tuo account."
                  value={email ?? undefined}
                  soon
                />
                <SettingsItem
                  title="Password"
                  description="Aggiorna la password del tuo account."
                  value="••••••••"
                  soon
                />
              </div>
            </section>

            <section id="privacy" className="settings-section">
              <LineTitle as="h2" textClassName="settings-section__title">
                Privacy
              </LineTitle>
              <div className="settings-section__items">
                <div className="settings-item settings-item--link">
                  <div className="settings-item__copy">
                    <h3>I tuoi dati</h3>
                    <p>Scopri come vengono trattate le informazioni del tuo account.</p>
                  </div>
                  <Link to={PATHS.privacy} className="settings-item__action">
                    Informativa
                  </Link>
                </div>
              </div>
            </section>
          </div>

          <SettingsSessionPanel
            nickname={player.nickname}
            message={sessionMessage}
            onDelete={() => setSessionMessage('L’eliminazione dell’account è in arrivo.')}
          />
        </div>
      </div>
    </main>
  )
}
