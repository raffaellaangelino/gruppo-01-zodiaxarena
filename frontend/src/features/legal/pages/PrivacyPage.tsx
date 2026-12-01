import { useNavigate } from 'react-router'
import { PATHS } from '@/app/paths'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { PublicPage } from '@/features/landing/components/PublicPage'
import { LegalNoticePanel } from '@/features/legal/components/LegalNoticePanel'

/** Testo provvisorio: l'informativa la scrive il team con il consulente legale. */
const PLACEHOLDER =
  'Testo dell’informativa, a cura del team. Paragrafi brevi, una sola idea per paragrafo, termini spiegati la prima volta che compaiono.'

const SECTIONS: { id: string; title: string; lead?: string }[] = [
  { id: 'chi-tratta-i-dati', title: 'Chi tratta i tuoi dati' },
  {
    id: 'dati-raccolti',
    title: 'Quali dati raccogliamo',
    lead: 'Email, nickname, le tue carte, i tuoi Cieli, le partite e gli scambi.',
  },
  {
    id: 'data-di-nascita',
    title: 'La data di nascita',
    lead: 'Ci serve per calcolare il tuo segno.',
  },
  { id: 'conservazione', title: 'Per quanto tempo' },
  { id: 'diritti', title: 'I tuoi diritti' },
  { id: 'contatti', title: 'Contatti' },
]

/**
 * Informativa privacy: una pagina di sola lettura, una colonna da 680 px come i testi della Guida.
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
          <p className="mt-3 text-text-muted type-caption">Ultimo aggiornamento: da definire</p>
        </header>

        <LegalNoticePanel />

        <ol className="mt-10 flex flex-col gap-8">
          {SECTIONS.map((section, i) => (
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
                  {PLACEHOLDER}
                </p>
              </section>
            </li>
          ))}
        </ol>
      </main>
    </PublicPage>
  )
}
