import { useNavigate } from 'react-router'
import { PATHS } from '@/app/paths'
import { PageHeader } from '@/components/layout/PageHeader'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { TilePanel } from '@/components/panels/TilePanel'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { LegalNoticePanel } from '@/features/legal/components/LegalNoticePanel'
import {
  PRIVACY_PLACEHOLDER,
  PRIVACY_SECTIONS,
  PRIVACY_UPDATED,
} from '@/features/legal/privacyText'

/**
 * Privacy nel gioco (`/impostazioni/privacy`, da «Leggi ›» nelle Impostazioni): la stessa
 * informativa della pagina pubblica, dentro il gioco e nel suo stile. Semplice da leggere (rev.
 * 06/12, richiesta dell'utente): una colonna centrata, in testata «Privacy» e «Torna indietro», una
 * riga che dice cosa c'è, l'avviso del testo segnaposto e un solo pannello con le sezioni, ognuna
 * con il suo titolo e il testo, separate da una linea. Niente indice né numeri: sono sei sezioni
 * brevi e si leggono in un colpo d'occhio. Su desktop la pagina resta ferma e scorre il pannello.
 * «Torna indietro» riporta dove eri, oppure alle Impostazioni se la pagina è stata aperta da un
 * collegamento diretto.
 */
export function GamePrivacyPage() {
  const navigate = useNavigate()
  // React Router numera le voci della cronologia: idx 0 = si è entrati qui direttamente
  const canGoBack = ((window.history.state as { idx?: number } | null)?.idx ?? 0) > 0
  const back = () => (canGoBack ? navigate(-1) : navigate(PATHS.settings))

  return (
    <main className="mx-auto flex w-full max-w-[52rem] flex-col px-4 pt-(--shell-top) pb-[calc(var(--shell-bottom)+2rem)] xl:h-dvh xl:pb-6">
      <title>Privacy · Zodiax Arena</title>
      <PorticoBackdrop />
      <PageHeader
        title="Privacy"
        aside={
          <SecondaryButton onClick={back} className="w-48 max-sm:w-full">
            Torna indietro
          </SecondaryButton>
        }
      >
        <p className="text-text-soft type-meta">
          Come trattiamo i tuoi dati · <span className="text-text-muted">{PRIVACY_UPDATED}</span>
        </p>
      </PageHeader>

      <div className="mt-2 shrink-0">
        <LegalNoticePanel />
      </div>

      <TilePanel
        aria-label="Informativa"
        className="tile-panel--scroll mt-5 flex flex-col xl:min-h-0 xl:flex-[0_1_auto] [&>.tile-panel\_\_content]:flex [&>.tile-panel\_\_content]:min-h-0 [&>.tile-panel\_\_content]:flex-col"
      >
        <div className="flex flex-col divide-y divide-line-soft px-6 md:px-8 xl:min-h-0 xl:overflow-y-auto xl:overscroll-contain">
          {PRIVACY_SECTIONS.map((section) => (
            <section
              key={section.id}
              aria-labelledby={`${section.id}-t`}
              className="flex flex-col gap-2 py-5"
            >
              <h2 id={`${section.id}-t`} className="type-h3 text-gold-bright">
                {section.title}
              </h2>
              <p className="text-text-soft type-body">
                {section.lead && <>{section.lead} </>}
                {PRIVACY_PLACEHOLDER}
              </p>
            </section>
          ))}
        </div>
      </TilePanel>
    </main>
  )
}
