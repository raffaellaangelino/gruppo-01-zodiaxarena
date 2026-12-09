import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router'
import { packOpeningPath } from '@/app/paths'
import { PageHeader } from '@/components/layout/PageHeader'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { PackConfirmDialog } from '@/features/shop/components/PackConfirmDialog'
import { PackPanel } from '@/features/shop/components/PackPanel'
import { ShopMobile } from '@/features/shop/components/ShopMobile'
import { MEDIA } from '@/config/breakpoints'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { randomId } from '@/lib/uuid'
import { TrustBand } from '@/features/shop/components/TrustBand'
import { SHOP_COPY } from '@/features/shop/messages'
import { usePurchasePack, useShop } from '@/features/shop/queries'
import type { ShopPack } from '@/features/shop/types'
import { CreditAmount } from '@/components/ui/CreditAmount'

const COPY = SHOP_COPY

/**
 * Negozio (S04, tavola Negozio, FOUNDATIONS §6b-octies): tre pacchetti alla pari ordinati per
 * prezzo, senza un pacchetto in vetrina (la trasparenza viene prima della vendita); in alto il
 * saldo; in basso la banda della trasparenza. APRI chiede conferma con la conseguenza, poi si
 * passa all'apertura. Su desktop sta in uno schermo (1440 × 900). Su telefono (sotto i 768 px) è
 * un'altra disposizione: {@link ShopMobile}, le buste al centro e il resto in una finestra.
 */
export function ShopPage() {
  const shop = useShop()
  const purchase = usePurchasePack()
  const navigate = useNavigate()
  const isTablet = useMediaQuery(MEDIA.tablet)

  const location = useLocation()

  // "Aprine un altro" dal riepilogo: si torna qui con la conferma dello stesso pacchetto già aperta
  const reopen = (location.state as { reopen?: string } | null)?.reopen
  const [chosen, setChosen] = useState<{ pack: ShopPack; key: string } | null>(() => {
    const pack = shop.packs.find((p) => p.code === reopen && p.available)
    return pack ? { pack, key: randomId() } : null
  })
  // Poi la richiesta si toglie dalla navigazione, così non si riapre ricaricando
  useEffect(() => {
    if (reopen) navigate(location.pathname, { replace: true, state: null })
  }, [reopen, navigate, location.pathname])

  const open = (pack: ShopPack) => {
    purchase.reset()
    // Una chiave per tentativo dell'utente: un doppio clic non compra due volte (contratto §6.2)
    setChosen({ pack, key: randomId() })
  }

  const confirm = () => {
    if (!chosen) return
    purchase.mutate(
      { code: chosen.pack.code, idempotencyKey: chosen.key },
      { onSuccess: (opening) => navigate(packOpeningPath(opening.openingId, chosen.pack.code)) },
    )
  }

  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col gap-6 px-4 pt-(--shell-top) pb-[calc(var(--shell-bottom)+1rem)] max-md:h-dvh max-md:gap-4 max-md:overflow-hidden md:pb-[calc(var(--shell-bottom)+1.5rem)] xl:px-8 xl:pb-8 [@media(max-height:50rem)]:gap-4 xl:[@media(max-height:50rem)]:pb-3">
      <title>{`${COPY.title} · Zodiax Arena`}</title>
      <PorticoBackdrop />
      <PageHeader
        title={COPY.title}
        // Il saldo sta già nell'intestazione: su telefono, dove le due righe sono una sopra l'altra,
        // si toglie qui (su desktop resta, accanto al titolo, come nella tavola)
        aside={
          isTablet && (
            <p>
              <CreditAmount amount={shop.balance} size="m" />
            </p>
          )
        }
      />

      {/* Pacchetti subito sotto il titolo e banda subito sotto i pacchetti, con la spaziatura delle
          altre pagine; i tre pannelli sono alti uguali senza vuoti dentro (PackPanel) */}
      {isTablet ? (
        <>
          <div className="flex flex-row gap-6">
            {shop.packs.map((pack) => (
              <PackPanel
                key={pack.code}
                pack={pack}
                balance={shop.balance}
                onOpen={() => open(pack)}
              />
            ))}
          </div>
          <TrustBand sunCounter={shop.sunCounter} />
        </>
      ) : (
        <ShopMobile shop={shop} onOpen={open} />
      )}

      {chosen && (
        <PackConfirmDialog
          pack={chosen.pack}
          balance={shop.balance}
          busy={purchase.isPending}
          failed={purchase.isError}
          onConfirm={confirm}
          onClose={() => setChosen(null)}
        />
      )}
    </main>
  )
}
