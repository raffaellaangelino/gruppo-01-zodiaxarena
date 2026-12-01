import { newTradePath } from '@/app/paths'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { FormAlert } from '@/components/ui/FormAlert'
import { Icon } from '@/components/ui/Icon'
import { TertiaryButton, TertiaryLink } from '@/components/ui/TertiaryButton'
import { TradeStrip } from '@/features/trades/components/TradeStrip'
import { TRADES_COPY, tradeStatusView } from '@/features/trades/messages'
import type { Trade, TradeDraft } from '@/features/trades/types'

/** Proprietà di {@link TradeRow}. */
export interface TradeRowProps {
  trade: Trade
  /** Ritira (solo le proposte inviate in attesa). */
  onWithdraw?: () => void
  withdrawing?: boolean
  error?: string
}

const TONE_CLASSES = {
  success: 'text-success',
  danger: 'text-danger',
  warning: 'text-warning',
  muted: 'text-text-muted',
  gold: 'text-gold-bright',
} as const

/** Stato della navigazione che precompila il tavolo dello scambio. */
export interface TradeTableState {
  draft: TradeDraft
  /** Scambio ricevuto a cui si risponde con una controproposta: si rifiuta all'invio. */
  replaces?: number
}

/**
 * Riga di uno scambio (tavole Scambi-Inviati e -Conclusi): controparte, stato con icona e nome
 * (mai solo il colore), le carte, la spiegazione con la data e l'azione che ha senso: Ritira se
 * è in attesa, Rifai o Riproponi se non è andato, niente se è concluso.
 */
export function TradeRow({ trade, onWithdraw, withdrawing = false, error }: TradeRowProps) {
  const { counterpart } = trade
  const view = tradeStatusView(trade)
  const draft: TradeTableState = {
    draft: { counterpart, give: trade.give, receive: trade.receive },
  }
  const canRedo = ['DECLINED', 'EXPIRED', 'WITHDRAWN', 'INVALID'].includes(trade.status)

  return (
    <li className="flex flex-wrap items-center gap-x-4 gap-y-2 border-t border-line-soft py-3 xl:flex-nowrap">
      <PlayerAvatar player={counterpart} size={40} />
      <span className="w-28 shrink-0 truncate text-text type-body-strong">
        {counterpart.nickname}
      </span>
      <span
        className={`flex w-36 shrink-0 items-center gap-1.5 type-meta-strong ${TONE_CLASSES[view.tone]}`}
      >
        <Icon name={view.icon} size={16} />
        {view.label}
      </span>
      <TradeStrip give={trade.give} receive={trade.receive} />
      <span className="min-w-0 basis-full text-text-muted type-meta md:flex-1 md:basis-auto xl:truncate">
        {view.detail}
      </span>
      <span className="ml-auto flex items-center">
        {trade.status === 'PENDING' && trade.direction === 'SENT' && onWithdraw && (
          <TertiaryButton
            tone="risk"
            icon="chiudi"
            onClick={onWithdraw}
            disabled={withdrawing}
            aria-label={`${TRADES_COPY.withdraw} la proposta a ${counterpart.nickname}`}
          >
            {TRADES_COPY.withdraw}
          </TertiaryButton>
        )}
        {canRedo && (
          <TertiaryLink
            to={newTradePath(counterpart.id)}
            state={draft}
            icon="scambi"
            aria-label={`${TRADES_COPY.repropose} lo scambio a ${counterpart.nickname}`}
          >
            {trade.status === 'INVALID' && trade.direction === 'SENT'
              ? TRADES_COPY.redo
              : TRADES_COPY.repropose}
          </TertiaryLink>
        )}
      </span>
      {error && (
        <div className="basis-full">
          <FormAlert>{error}</FormAlert>
        </div>
      )}
    </li>
  )
}
