import { useNavigate } from 'react-router'
import { PATHS } from '@/app/paths'
import { PAGE_DESCRIPTIONS } from '@/app/pageDescriptions'
import { PageMeta } from '@/app/seo'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { PublicPage } from '@/features/landing/components/PublicPage'
import { LegalNoticePanel } from '@/features/legal/components/LegalNoticePanel'
import {
  PRIVACY_PLACEHOLDER,
  PRIVACY_SECTIONS,
  PRIVACY_UPDATED,
} from '@/features/legal/privacyText'

/**
 * Informativa privacy pubblica (dalla landing e dall'iscrizione; nel gioco c'è `GamePrivacyPage`):
 * una pagina di sola lettura, una colonna da 680 px come i testi della Guida.
 * In alto "Torna indietro" riporta dove eri (la landing, l'iscrizione) o, se la pagina è stata
 * aperta da un collegamento diretto, alla home. Sei sezioni brevi, nessun indice: si leggono in
 * un colpo d'occhio. Finché il testo legale non c'è, l'avviso lo dichiara.
 */
export function PrivacyPage() {
  const navigate = useNavigate()
  // React Router numera le voci della cronologia: idx 0 = si è entrati qui direttamente
  const canGoBack = ((window.history.state as { idx?: number } | null)?.idx ?? 0) > 0
  const back = () => (canGoBack ? navigate(-1) : navigate(PATHS.home))

  return (
    <PublicPage current="privacy">
      <title>Informativa privacy · Zodiax Arena</title>
      <PageMeta description={PAGE_DESCRIPTIONS.privacy} />
      <main
        id="contenuto"
        className="mx-auto w-full max-w-170 px-4 pt-[calc(var(--shell-top)+2rem)] pb-16 sm:px-6"
      >
        <SecondaryButton onClick={back} className="w-48">
          Torna indietro
        </SecondaryButton>

        <header className="mt-10">
          <p className="type-eyebrow tracking-[0.14em] text-gold uppercase">Informativa</p>
          <h1 className="mt-2 text-text type-h1-m sm:type-h1">Privacy</h1>
          <p className="mt-3 text-text-muted type-caption">{PRIVACY_UPDATED}</p>
        </header>

        <LegalNoticePanel />

        <ol className="mt-10 flex flex-col gap-8">
          {PRIVACY_SECTIONS.map((section, i) => (
            <li key={section.id}>
              <section id={section.id} aria-labelledby={`${section.id}-t`}>
                <h2
                  id={`${section.id}-t`}
                  className="flex items-baseline gap-3 text-text uppercase type-h3-compact"
                >
                  <span className="font-display text-gold">{i + 1}</span>
                  {section.title}
                </h2>
                <p className="mt-2 text-text-soft type-body">
                  {section.lead && <>{section.lead} </>}
                  {PRIVACY_PLACEHOLDER}
                </p>
              </section>
            </li>
          ))}
        </ol>
      </main>
    </PublicPage>
  )
}
