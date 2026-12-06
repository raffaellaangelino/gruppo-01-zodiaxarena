import { HighlightsTiles } from '@/features/home/components/HighlightsTiles'
import type { HomeLayoutProps } from '@/features/home/components/HomeDesktop'
import { HomeScene } from '@/features/home/components/HomeScene'
import { NextMovePanel } from '@/features/home/components/NextMovePanel'
import { buildHighlights } from '@/features/home/highlights'
import { pickNextMove } from '@/features/home/nextMove'

/**
 * Home mobile (FOUNDATIONS §6b-ter): la pagina scorre, ma la scena e "Nuova sfida" stanno nel
 * primo schermo. Sotto: la prossima mossa, poi le quattro Tessere.
 */
export function HomeMobile({ home, player }: HomeLayoutProps) {
  const move = pickNextMove(home.waiting)
  return (
    <div className="relative pb-[calc(var(--shell-bottom)+var(--za-space-4))]">
      <div className="flex min-h-140 flex-col justify-end px-4">
        <HomeScene compact rewarded={home.rewardedChallenges} />
      </div>
      <div className="mt-4 flex flex-col gap-4 px-4">
        {move && <NextMovePanel move={move} deckValid={home.deck?.valid !== false} compact />}
        <HighlightsTiles highlights={buildHighlights(home, player, 'tile')} />
      </div>
    </div>
  )
}
