import { HighlightsTiles } from '@/features/home/components/HighlightsTiles'
import type { HomeLayoutProps } from '@/features/home/components/HomeDesktop'
import { HomeScene } from '@/features/home/components/HomeScene'
import { NextMovePanel } from '@/features/home/components/NextMovePanel'
import { buildHighlights } from '@/features/home/highlights'
import { pickNextMove } from '@/features/home/nextMove'

/**
 * Home mobile (FOUNDATIONS §6b-ter): la scena e "Nuova sfida" nel primo schermo; sotto, la prossima
 * mossa e le quattro Tessere. Su telefono (rev. 07/12) le Tessere sono una fila che scorre di lato e
 * la scena prende l'altezza che resta: senza una prossima mossa la Home sta tutta in uno schermo.
 */
export function HomeMobile({ home, player, rewarded, summaryStatus }: HomeLayoutProps) {
  const move = home && pickNextMove(home.waiting)
  return (
    <div className="relative pb-[calc(var(--shell-bottom)+var(--za-space-4))]">
      <div className="flex min-h-[max(20rem,calc(100dvh-var(--shell-top)-var(--shell-bottom)-12rem))] flex-col justify-end px-4 md:min-h-140">
        <HomeScene compact rewarded={rewarded} />
      </div>
      <div className="mt-4 flex flex-col gap-4 px-4">
        {move && <NextMovePanel move={move} deckValid={home?.deck?.valid !== false} compact />}
        {home ? (
          <HighlightsTiles highlights={buildHighlights(home, player, 'tile')} />
        ) : (
          <div className="flex min-h-36 items-center">{summaryStatus}</div>
        )}
      </div>
    </div>
  )
}
