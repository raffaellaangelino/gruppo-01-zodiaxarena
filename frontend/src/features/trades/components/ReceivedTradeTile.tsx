import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { TilePanel } from '@/components/panels/TilePanel'
import { GoldButton } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { TradeStrip } from '@/features/trades/components/TradeStrip'
import { TRADES_COPY } from '@/features/trades/messages'
import { sideCount } from '@/features/trades/tradable'
import type { Trade } from '@/features/trades/types'

/**
 * Una proposta ricevuta (tavola Scambi, "Da rispondere"): chi la manda e quando, le carte che dai
 * e quelle che ricevi, e "Rispondi", che apre la proposta con le conseguenze.
 */
export function ReceivedTradeTile({ trade, onAnswer }: { trade: Trade; onAnswer: () => void }) {
  const { counterpart } = trade
  return (
    <TilePanel aria-label={`Proposta di ${counterpart.nickname}`}>
      <div className="flex flex-wrap items-center gap-x-8 gap-y-4 px-6 py-5">
        <span className="flex min-w-48 items-center gap-4">
          <PlayerAvatar player={counterpart} size={64} />
          <span className="flex flex-col gap-1">
            <span className="font-display text-[1.125rem] font-bold tracking-[0.04em] text-text uppercase">
              {counterpart.nickname}
            </span>
            <span className="flex items-center gap-1.5 text-text-muted type-meta">
              <Icon name="scadenza" size={14} />
              {TRADES_COPY.receivedAgo(trade.createdAt)}
            </span>
          </span>
        </span>
        <span className="flex flex-col gap-2">
          <span className="flex gap-12 type-eyebrow tracking-[0.1em] text-gold uppercase">
            <span>
              {TRADES_COPY.give} {sideCount(trade.give)}
            </span>
            <span>
              {TRADES_COPY.receive} {sideCount(trade.receive)}
            </span>
          </span>
          <TradeStrip give={trade.give} receive={trade.receive} />
        </span>
        <GoldButton onClick={onAnswer} className="ml-auto w-44 max-sm:w-full">
          {TRADES_COPY.answer}
        </GoldButton>
      </div>
    </TilePanel>
  )
}
