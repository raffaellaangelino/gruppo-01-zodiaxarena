import { TilePanel } from '@/components/panels/TilePanel'
import { Coin } from '@/components/ui/Coin'
import { GoldButton } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { SlotTokens } from '@/features/shop/components/SlotTokens'
import { slotsText } from '@/features/shop/slots'
import { SHOP_COPY } from '@/features/shop/messages'
import { packArt } from '@/features/shop/packArt'
import type { ShopPack } from '@/features/shop/types'
import { calendarDaysUntil } from '@/lib/dates'
import { CreditAmount } from '@/components/ui/CreditAmount'

const COPY = SHOP_COPY

/** Proprietà di {@link PackPanel}. */
export interface PackPanelProps {
  pack: ShopPack
  balance: number
  onOpen: () => void
}

/**
 * Un pacchetto in vendita (tavola Negozio, gen_ng.pack_panel): busta, nome e ruolo; la struttura
 * per slot con il testo, la garanzia e il limite; Moneta e prezzo, APRI e, sotto, il saldo dopo
 * oppure il motivo per cui è spento ("Ti mancano 40 crediti", "Già aperto in questo ciclo").
 */
export function PackPanel({ pack, balance, onOpen }: PackPanelProps) {
  const ok = pack.available
  return (
    <TilePanel as="article" aria-label={pack.name} className="md:flex-1">
      <div className="flex h-full flex-col items-center gap-3 px-4 pt-6 pb-5 text-center xl:px-7 [@media(max-height:50rem)]:gap-2 [@media(max-height:50rem)]:pt-4 [@media(max-height:50rem)]:pb-4">
        <img
          src={packArt(pack.code)}
          fetchPriority="high"
          alt={`Pacchetto ${pack.name}, ${pack.cardCount} carte`}
          className="h-[11.5rem] w-auto drop-shadow-[0_18px_24px_rgb(0_0_0/55%)] sm:h-[13.5rem] xl:h-[clamp(5rem,calc(100dvh-44.5rem),13.5rem)]"
        />
        <div className="flex flex-col items-center gap-1">
          <h2 className="type-h3 tracking-[0.08em] text-gold-bright uppercase">{pack.name}</h2>
          <p className="text-text-soft type-meta">{pack.role}</p>
        </div>
        <div className="flex w-full flex-col items-center gap-2 border-y border-line-soft py-3">
          <SlotTokens slots={pack.slots} />
          {/* Due righe riservate alla composizione: i pannelli restano alti uguali senza spingere
              il prezzo in fondo. Garanzia e limite della Luna Piena li dice già il sottotitolo. */}
          <span className="min-h-[2.8em] text-text-muted type-meta">
            {COPY.cards(pack.cardCount)} · {slotsText(pack.slots)}
          </span>
        </div>
        <div className="flex flex-col items-center gap-2 pt-1">
          <p>
            <CreditAmount amount={pack.price} size="l" tone={ok ? 'gold' : 'muted'} />
          </p>
          <GoldButton onClick={onOpen} disabled={!ok} className="w-50">
            {COPY.open}
          </GoldButton>
          <PackState pack={pack} balance={balance} />
        </div>
      </div>
    </TilePanel>
  )
}

/** Sotto APRI: il saldo dopo l'acquisto, oppure perché non si può aprire. */
export function PackState({ pack, balance }: { pack: ShopPack; balance: number }) {
  if (pack.unavailableReason === 'LIMIT_REACHED') {
    const days = pack.availableAgainAt ? calendarDaysUntil(pack.availableAgainAt) : 0
    return (
      <span className="inline-flex items-center gap-1.5 font-bold text-text-muted type-meta">
        <Icon name="luna-piena" size={16} />
        {COPY.limitReached(days)}
      </span>
    )
  }
  if (pack.unavailableReason === 'INSUFFICIENT_CREDITS') {
    return (
      <span className="inline-flex items-center gap-1.5 font-bold text-warning type-meta">
        <Coin size={16} />
        {COPY.short(pack.price - balance)}
      </span>
    )
  }
  return (
    <span className="text-text-muted type-meta">
      {COPY.balanceAfter} <b className="text-text">{balance - pack.price}</b>
    </span>
  )
}
