import { useState, type ReactNode } from 'react'
import { Link, useNavigate } from 'react-router'
import { PATHS } from '@/app/paths'
import { PageHeader } from '@/components/layout/PageHeader'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { TilePanel } from '@/components/panels/TilePanel'
import { LineTitle } from '@/components/ui/LineTitle'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import { useAuth } from '@/features/auth/useAuth'
import { usePlayerSummary } from '@/features/player/queries'
import { getJwtSubject } from '@/lib/jwt'
import {
  EmailDialog,
  NicknameDialog,
  PasswordDialog,
} from '@/features/settings/components/AccountDialogs'
import { SETTINGS_COPY as COPY } from '@/features/settings/messages'

/** Azione che il backend non ha ancora: si legge, non si preme. */
function Soon() {
  return <span className="text-text-muted type-meta">In arrivo</span>
}

/**
 * Una riga delle impostazioni (tavola Impostazioni): nome a sinistra, valore al centro, azione a
 * destra. Su telefono si impila.
 */
function Row({
  label,
  value,
  note,
  action,
}: {
  label: string
  value: ReactNode
  note?: string
  action: ReactNode
}) {
  return (
    <li className="grid gap-x-6 gap-y-1 border-t border-line-soft py-4 sm:grid-cols-[11rem_minmax(0,1fr)_auto] sm:items-center">
      <span className="text-text-muted type-meta">{label}</span>
      <span className="flex min-w-0 flex-col gap-0.5">
        <span className="truncate text-text type-body">{value}</span>
        {note && <span className="text-text-muted type-caption">{note}</span>}
      </span>
      <span className="sm:text-right">{action}</span>
    </li>
  )
}

/**
 * Impostazioni (tavola Impostazioni): Account e Privacy in righe a filo, a destra il pannello
 * Uscita con Esci ed Elimina l'account. Email, password e nickname si cambiano in una finestra
 * (`AccountDialogs`); quello che il backend non permette ancora (scaricare i dati, eliminare
 * l'account) si legge "In arrivo", senza pulsanti che non fanno nulla. La tavola ha anche "Note
 * del Rotolo", che il gioco non ha ancora: qui non c'è.
 */
export function SettingsPage() {
  const player = usePlayerSummary()
  const { token, logout } = useAuth()
  const navigate = useNavigate()
  const email = token ? getJwtSubject(token) : null
  const [editing, setEditing] = useState<'email' | 'password' | 'nickname' | null>(null)
  const close = () => setEditing(null)
  const change = (what: 'email' | 'password' | 'nickname', label: string) => (
    <TertiaryButton
      icon="modifica"
      onClick={() => setEditing(what)}
      aria-label={`${COPY.change} ${label}`}
    >
      {COPY.change}
    </TertiaryButton>
  )

  return (
    <main className="mx-auto w-full max-w-[90rem] px-4 pt-(--shell-top) pb-[calc(var(--shell-bottom)+2rem)] xl:px-8">
      <title>Impostazioni · Zodiax Arena</title>
      <PorticoBackdrop />
      <PageHeader title="Impostazioni" />

      <div className="mt-6 grid items-start gap-8 xl:grid-cols-[minmax(0,1fr)_27rem]">
        <div className="flex flex-col gap-8">
          <section aria-labelledby="impostazioni-account">
            <div id="impostazioni-account">
              <LineTitle stretch textClassName="type-h2">
                Account
              </LineTitle>
            </div>
            <ul className="mt-3">
              <Row
                label="Email"
                value={email ?? '—'}
                action={email ? change('email', "l'email") : <Soon />}
              />
              <Row label="Password" value="••••••••••" action={change('password', 'la password')} />
              <Row
                label="Nickname"
                value={player.nickname}
                note="Il nickname è pubblico: lo vedono gli altri giocatori."
                action={change('nickname', 'il nickname')}
              />
            </ul>
          </section>

          <section aria-labelledby="impostazioni-privacy">
            <div id="impostazioni-privacy">
              <LineTitle stretch textClassName="type-h2">
                Privacy
              </LineTitle>
            </div>
            <ul className="mt-3">
              <Row
                label="I tuoi dati"
                value="Email, nickname, collezione e partite"
                action={<Soon />}
              />
              <Row
                label="Informativa"
                value="Come trattiamo i tuoi dati"
                action={
                  <Link
                    to={PATHS.privacy}
                    className="text-gold-bright no-underline type-meta-strong hover:underline"
                  >
                    Leggi ›
                  </Link>
                }
              />
            </ul>
          </section>
        </div>

        <TilePanel aria-label="Uscita">
          <div className="flex flex-col gap-4 px-6 pt-5 pb-6">
            <LineTitle stretch>Uscita</LineTitle>
            <p className="text-text-soft type-meta">
              Esci da questo dispositivo. La tua collezione resta al sicuro.
            </p>
            <SecondaryButton
              onClick={() => {
                logout()
                navigate(PATHS.home, { replace: true })
              }}
              className="w-40"
            >
              Esci
            </SecondaryButton>
            <span className="h-px bg-line-soft" />
            <p className="text-text-soft type-meta">
              Elimina per sempre account, collezione e Cielo.
            </p>
            <span className="flex flex-wrap items-center gap-3">
              <TertiaryButton tone="risk" icon="elimina" disabled>
                Elimina l&apos;account
              </TertiaryButton>
              <Soon />
            </span>
          </div>
        </TilePanel>
      </div>
      {editing === 'email' && email && <EmailDialog current={email} onClose={close} />}
      {editing === 'password' && <PasswordDialog onClose={close} />}
      {editing === 'nickname' && <NicknameDialog current={player.nickname} onClose={close} />}
    </main>
  )
}
