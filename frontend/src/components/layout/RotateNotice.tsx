import logoUrl from '@/assets/images/logo.webp'

/**
 * Telefono in orizzontale (decisione dell'utente, 07/12: il gioco è solo in verticale). Il browser
 * non lascia bloccare la rotazione, quindi sopra tutta l'app compare questo avviso finché il
 * telefono non torna dritto; il contenuto sotto resta com'era (nessuno stato perso). Solo CSS: vale
 * per gli schermi touch bassi in orizzontale, non per le finestre del desktop.
 */
export function RotateNotice() {
  return (
    <div
      role="alert"
      className="fixed inset-0 z-[100] hidden flex-col items-center justify-center gap-4 bg-bg-deep px-8 text-center [@media(orientation:landscape)_and_(height<32rem)_and_(pointer:coarse)]:flex"
    >
      <img src={logoUrl} alt="" width={96} height={45} />
      <svg
        viewBox="0 0 64 64"
        className="size-16 text-gold-bright"
        aria-hidden="true"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
      >
        {/* Il telefono di traverso e la freccia che lo riporta dritto */}
        <rect x="14" y="20" width="36" height="22" rx="4" opacity="0.45" />
        <rect x="22" y="8" width="20" height="40" rx="4" />
        <circle cx="32" cy="42" r="1.5" fill="currentColor" stroke="none" />
        <path d="M50 46a18 18 0 0 1-12 10" strokeLinecap="round" />
        <path d="M37 52l1 4 4-1" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
      <p className="font-display text-[1.25rem] font-bold text-text">Ruota il telefono</p>
      <p className="max-w-sm text-text-soft type-body">
        Zodiax Arena si gioca in verticale. Tieni il telefono dritto per continuare.
      </p>
    </div>
  )
}
