import { useEffect, useRef, useState } from 'react'
import { Dialog } from '@/components/overlay/Dialog'
import { Meridian } from '@/components/progress/Meridian'
import { CreditAmount } from '@/components/ui/CreditAmount'
import { GoldButton } from '@/components/ui/GoldButton'
import { PackState } from '@/features/shop/components/PackPanel'
import { SlotTokens } from '@/features/shop/components/SlotTokens'
import { TrustBand } from '@/features/shop/components/TrustBand'
import { SHOP_COPY } from '@/features/shop/messages'
import { packArt } from '@/features/shop/packArt'
import { slotsText } from '@/features/shop/slots'
import type { ShopCatalog, ShopPack } from '@/features/shop/types'

const COPY = SHOP_COPY

/**
 * Negozio su telefono (rev. 07/12, richiesta dell'utente: «ogni pacchetto al centro», niente
 * pannelli lunghi da scorrere). Al centro solo le buste: scorrono di lato e si fermano al centro, le
 * vicine più piccole e spente ai lati (un tocco le porta al centro); la busta è alta quanto lo
 * spazio che resta, così la pagina sta in uno schermo anche sui telefoni bassi. Sotto, per la busta
 * al centro, solo ciò che serve per decidere: nome, ruolo, dorsi e numero di carte, prezzo, APRI e
 * il saldo dopo (o il motivo per cui è spento). Le garanzie e le probabilità (banda della
 * trasparenza e composizione per esteso) stanno in un foglio che sale dal basso; sulla riga che lo
 * apre resta il contatore del Sole, perché cambia a ogni pacchetto.
 */
export function ShopMobile({
  shop,
  onOpen,
}: {
  shop: ShopCatalog
  onOpen: (pack: ShopPack) => void
}) {
  const rail = useRef<HTMLDivElement>(null)
  const [current, setCurrent] = useState(0)
  const [details, setDetails] = useState(false)
  // Le buste ai lati si scaricano dopo quella al centro: insieme si dividevano la banda e la busta
  // che si vede arrivava tardi quanto le altre (al più 1,5 s dopo, se quella al centro tarda)
  const [sidesReady, setSidesReady] = useState(false)
  useEffect(() => {
    const t = window.setTimeout(() => setSidesReady(true), 1500)
    return () => window.clearTimeout(t)
  }, [])
  const pack = shop.packs[current] ?? shop.packs[0]
  const sunLeft = shop.sunCounter.total - shop.sunCounter.done

  const onScroll = () => {
    const el = rail.current
    const first = el?.firstElementChild as HTMLElement | null
    if (!el || !first) return
    const i = Math.round(el.scrollLeft / first.offsetWidth)
    setCurrent(Math.min(Math.max(i, 0), shop.packs.length - 1))
  }
  const show = (i: number) => {
    const el = rail.current?.children[i] as HTMLElement | undefined
    el?.scrollIntoView({ behavior: 'smooth', block: 'nearest', inline: 'center' })
  }

  if (!pack) return null
  const ok = pack.available

  return (
    <div className="flex min-h-0 flex-1 flex-col justify-center">
      {/* Le buste: una al centro, le altre sporgono ai lati (padding del 20% per centrare la prima e
          l'ultima) */}
      <div
        ref={rail}
        onScroll={onScroll}
        className="-mx-4 flex shrink-0 snap-x snap-mandatory [scrollbar-width:none] overflow-x-auto overscroll-x-contain px-[20%] [&::-webkit-scrollbar]:hidden"
      >
        {shop.packs.map((p, i) => (
          <button
            key={p.code}
            type="button"
            aria-label={COPY.showPack(p.name)}
            aria-current={i === current ? 'true' : undefined}
            onClick={() => show(i)}
            className="flex w-[60vw] shrink-0 cursor-pointer snap-center justify-center border-0 bg-transparent p-0"
          >
            <img
              src={i === 0 || sidesReady ? packArt(p.code) : undefined}
              onLoad={i === 0 ? () => setSidesReady(true) : undefined}
              alt=""
              // La busta al centro all'apertura è l'elemento principale del primo schermo (LCP)
              fetchPriority={i === 0 ? 'high' : 'low'}
              className={`aspect-[480/744] h-[clamp(9rem,calc(100dvh-30rem),20rem)] w-auto drop-shadow-[0_18px_24px_rgb(0_0_0/55%)] transition-[transform,opacity] duration-(--za-dur-base) ${
                i === current ? 'scale-100 opacity-100' : 'scale-[0.78] opacity-45'
              }`}
            />
          </button>
        ))}
      </div>

      <div aria-hidden="true" className="mt-3 flex justify-center gap-3">
        {shop.packs.map((p, i) => (
          <span
            key={p.code}
            className={`size-2 rotate-45 border border-gold transition-colors ${i === current ? 'bg-gold-bright' : ''}`}
          />
        ))}
      </div>

      {/* Il pacchetto al centro */}
      <section
        aria-label={pack.name}
        aria-live="polite"
        className="mt-4 flex flex-col items-center gap-1 text-center"
      >
        <h2 className="type-h3 tracking-[0.08em] text-gold-bright uppercase">{pack.name}</h2>
        <p className="text-text-soft type-meta">{pack.role}</p>
        <div className="mt-2 flex items-center gap-2">
          <SlotTokens slots={pack.slots} size={14} />
          <span className="text-text-muted type-meta">{COPY.cards(pack.cardCount)}</span>
        </div>
        <p className="sr-only">{slotsText(pack.slots)}</p>
      </section>

      <div className="mt-6 flex flex-col items-center gap-2">
        <div className="flex w-full items-center justify-center gap-5">
          <CreditAmount amount={pack.price} size="m" tone={ok ? 'gold' : 'muted'} />
          <GoldButton onClick={() => onOpen(pack)} disabled={!ok} className="w-44">
            {COPY.open}
          </GoldButton>
        </div>
        <PackState pack={pack} balance={shop.balance} />
        <button
          type="button"
          onClick={() => setDetails(true)}
          className="mt-3 flex w-full cursor-pointer items-center gap-3 rounded-control border-0 bg-surface-2/60 px-4 py-2.5 text-left inset-ring inset-ring-line-soft"
        >
          <span aria-hidden="true" className="shrink-0">
            <Meridian progress={shop.sunCounter} size={32} />
          </span>
          <span className="flex min-w-0 flex-1 flex-col">
            <span className="text-text type-meta-strong">{COPY.sunShort(sunLeft)}</span>
            <span className="text-gold-bright type-meta">{COPY.details} ›</span>
          </span>
        </button>
      </div>

      {details && (
        <Dialog
          sheet
          label={COPY.details}
          onClose={() => setDetails(false)}
          className="max-w-[36rem]"
        >
          <div className="flex flex-col gap-5 p-5 pt-6">
            <section className="flex flex-col gap-2 pr-12">
              <h2 className="type-eyebrow tracking-[0.12em] text-text-muted uppercase">
                {COPY.detailsOf(pack.name)}
              </h2>
              <div className="flex [&>span]:justify-start">
                <SlotTokens slots={pack.slots} />
              </div>
              <p className="text-text-soft type-meta">
                {COPY.cards(pack.cardCount)} · {slotsText(pack.slots)}
              </p>
            </section>
            <TrustBand sunCounter={shop.sunCounter} />
          </div>
        </Dialog>
      )}
    </div>
  )
}
