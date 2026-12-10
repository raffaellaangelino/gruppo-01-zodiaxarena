import { InlineError } from '@/components/ui/InlineError'
import { MEDIA } from '@/config/breakpoints'
import { HomeDesktop } from '@/features/home/components/HomeDesktop'
import { HomeMobile } from '@/features/home/components/HomeMobile'
import { useHomeSummary } from '@/features/home/queries'
import { usePlayerSummary } from '@/features/player/queries'
import { useMediaQuery } from '@/hooks/useMediaQuery'

interface HomePageProps {
  pageTitle?: string | null
}

/**
 * Home del giocatore (S03, D-021, tavole Home scenica e Home mobile).
 * L’arena e l’azione principale sono disponibili mentre si carica il riepilogo.
 */
export function HomePage({ pageTitle = 'Home' }: HomePageProps) {
  const isDesktop = useMediaQuery(MEDIA.desktop)
  const player = usePlayerSummary()
  const { summary, rewarded, failed, retry } = useHomeSummary(player.deckIds[0] ?? null)
  const summaryStatus = failed ? (
    <InlineError message="Non riusciamo a caricare il riepilogo della Home." onRetry={retry} />
  ) : (
    <output className="text-text-soft type-meta">Caricamento del riepilogo…</output>
  )
  const layoutProps = { home: summary, player, rewarded, summaryStatus }

  return (
    <main className="relative min-h-dvh">
      {pageTitle && <title>{`${pageTitle} · Zodiax Arena`}</title>}
      {isDesktop ? <HomeDesktop {...layoutProps} /> : <HomeMobile {...layoutProps} />}
    </main>
  )
}
