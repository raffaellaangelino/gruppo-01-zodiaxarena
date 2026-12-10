import type { ReactNode } from 'react'
import type { Progress } from '@/domain/game'
import { MEDIA } from '@/config/breakpoints'
import { HighlightsBand } from '@/features/home/components/HighlightsBand'
import { HomeScene } from '@/features/home/components/HomeScene'
import { NextMovePanel } from '@/features/home/components/NextMovePanel'
import { buildHighlights } from '@/features/home/highlights'
import { pickNextMove } from '@/features/home/nextMove'
import type { HomeSummary } from '@/features/home/types'
import type { PlayerSummary } from '@/features/player/types'
import { useMediaQuery } from '@/hooks/useMediaQuery'

/** Proprietà delle due impaginazioni della Home. */
export interface HomeLayoutProps {
  home: HomeSummary | null
  rewarded: Progress | null
  summaryStatus: ReactNode
  player: PlayerSummary
}

/**
 * Home desktop (FOUNDATIONS §6c): niente scroll in 1440 × 900. A sinistra la scena,
 * a destra la prossima mossa, centrati ciascuno in verticale tra la barra e la Banda.
 */
export function HomeDesktop({ home, player, rewarded, summaryStatus }: HomeLayoutProps) {
  const isWide = useMediaQuery(MEDIA.wide)
  const move = home && pickNextMove(home.waiting)
  return (
    <div className="relative flex h-dvh min-h-180 flex-col pt-(--shell-top)">
      <div className="flex min-h-0 flex-1 items-center justify-between gap-8 pr-8 pl-19">
        <HomeScene compact={false} rewarded={rewarded} />
        {move && (
          <NextMovePanel
            move={move}
            deckValid={home?.deck?.valid !== false}
            compact={false}
            className="w-97.5 shrink-0"
          />
        )}
      </div>
      {home ? (
        <HighlightsBand
          highlights={buildHighlights(home, player, isWide ? 'band' : 'band-narrow')}
          className="mx-8 mb-6.5 h-24 shrink-0"
        />
      ) : (
        <div className="mx-8 mb-6.5 flex h-24 shrink-0 items-center">{summaryStatus}</div>
      )}
    </div>
  )
}
