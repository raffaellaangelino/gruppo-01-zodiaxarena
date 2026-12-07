import { useEffect, useState, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { skyWithCardPath } from '@/app/paths'
import { GameCard } from '@/components/game/GameCard'
import { GoldLink } from '@/components/ui/GoldButton'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { Icon } from '@/components/ui/Icon'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import { Medallion } from '@/components/ui/Medallion'
import {
  ELEMENT_ABILITY,
  ELEMENT_LABELS,
  ELEMENT_WITH_ARTICLE,
  SIGN_IN,
  PLANET_LABELS,
  SIGN_LABELS,
  TIER_LABELS,
} from '@/domain/labels'
import { ELEMENT_BEATS } from '@/domain/rules'
import type { Element, SignCode } from '@/domain/game'
import { printedStats } from '@/features/cards/stats'
import { COLLECTION_COPY } from '@/features/collection/messages'
import { TradeFriendPicker } from '@/features/collection/components/TradeFriendPicker'
import { useCardDetail, useMarkSeen } from '@/features/collection/queries'
import { useMyDeck } from '@/features/decks/queries'
import type { PlanetCode } from '@/domain/game'
import { SHOP_KEY } from '@/features/shop/queries'
import type { ShopCatalog } from '@/features/shop/types'
import { request } from '@/lib/http'
import type { CollectionEntry } from '@/features/collection/types'

const COPY = COLLECTION_COPY.detail

/** Le caselle del Cielo con l'articolo, per la frase "Nel Cielo Abisso il Sole è…". */
const SLOT_WITH_ARTICLE: Record<PlanetCode | 'ASCENDANT', string> = {
  SOLE: 'il Sole',
  LUNA: 'la Luna',
  MARTE: 'Marte',
  GIOVE: 'Giove',
  SATURNO: 'Saturno',
  MERCURIO: 'Mercurio',
  VENERE: 'Venere',
  ASCENDANT: "l'Ascendente",
}

/** Colore della rarità nel sopratitolo (versione leggibile come testo, dai token). */
const TIER_TEXT = {
  COMMON: 'text-tier-comune-text',
  RARE: 'text-tier-rara-text',
  EPIC: 'text-tier-epica-text',
  LEGENDARY: 'text-tier-leggendaria-text',
  ASCENDANT: 'text-tier-ascendente-text',
} as const

/** L'abilità dell'elemento dal suo codice nel backend. */
const ABILITY_ELEMENT: Record<string, Element> = {
  FIRE_ATK_1: 'FIRE',
  WATER_DEF_1: 'WATER',
  EARTH_PV_DAMAGE_MINUS_1: 'EARTH',
  AIR_RANDOM_STATS: 'AIR',
}

/** Un elemento del backend, se è uno dei quattro. */
const asElement = (code: string | undefined): Element | null =>
  code && code in ELEMENT_LABELS ? (code as Element) : null

/** Chi batte questo elemento (riserva se il dettaglio non arriva): il ciclo letto al contrario. */
const beatenBy = (element: Element): Element =>
  (Object.keys(ELEMENT_BEATS) as Element[]).find((e) => ELEMENT_BEATS[e] === element) ?? element

/** "di Fuoco", "d'Acqua". */
/** "nel Leone" → "del Leone", "nell'Ariete" → "dell'Ariete". */
const ofSign = (sign: SignCode) => `d${SIGN_IN[sign].slice(1)}`
const signed = (n: number) => (n < 0 ? `−${Math.abs(n)}` : `+${n}`)

/** Una statistica grande con la sua scomposizione ("17 · Attacco · 8 Toro + 9 Sole"). */
function Stat({ kind, value, parts }: { kind: 'atk' | 'def'; value: string; parts: string }) {
  return (
    <div className="flex items-center gap-3">
      <span
        className={`inline-flex h-12 min-w-20 items-center justify-center gap-1.5 rounded-pill px-4 font-display text-[1.375rem] font-black text-text tabular-nums ${
          kind === 'atk' ? 'bg-atk-card' : 'bg-def-card'
        }`}
      >
        <Icon name={kind} size={16} />
        {value}
      </span>
      <span className="flex flex-col">
        <span className="type-eyebrow tracking-[0.12em] text-text-muted uppercase">
          {kind === 'atk' ? COPY.attack : COPY.defense}
        </span>
        <span className="text-text type-meta">{parts}</span>
      </span>
    </div>
  )
}

/** Un riquadro d'identità (pianeta, segno, casa). */
function Block({ title, name, children }: { title: string; name: string; children: ReactNode }) {
  return (
    <div className="rounded-md flex flex-col gap-1 bg-bg-deep/50 p-4 shadow-[inset_0_0_0_1px_rgba(243,235,221,0.08)]">
      <span className="type-eyebrow tracking-[0.12em] text-gold uppercase">{title}</span>
      <span className="text-text type-body-strong">{name}</span>
      <span className="text-text-muted type-meta">{children}</span>
    </div>
  )
}

/** Proprietà di {@link CardDetail}. */
export interface CardDetailProps {
  entry: CollectionEntry
  /** Posizione nella lista da cui si è arrivati e quante sono. */
  index: number
  total: number
  onPrevious: () => void
  onNext: () => void
  /** Copie che si possono riciclare e quanto vale ognuna: "Ricicla +valore" apre la finestra. */
  recycle?: { copies: number; value: number; onRecycle: () => void }
}

/**
 * Dettaglio di una carta (X01, tavola Collezione-Dettaglio): la carta grande con precedente e
 * successiva nell'ordine della lista, le statistiche spiegate (il giocatore non deve fare conti),
 * pianeta, segno con il ciclo degli elementi e casa (o l'effetto dell'Ascendente), quante ne ha
 * e come ottenerla. Sotto, chi occupa la sua casella nel Cielo con cui giochi e le azioni: Usa nel
 * Cielo (porta al Cielo con la carta già nella casella, da salvare) e Proponi in scambio (sceglie l'amico
 * nella stessa finestra, poi il tavolo con la carta sul lato DAI) e Ricicla (apre "Ricicla i
 * doppioni" con questa carta).
 *
 * Ciclo degli elementi, abilità, copie riciclabili e come ottenerla vengono dal backend
 * (`GET /api/cards/{id}/detail`); finché non arrivano (o se non risponde) restano i valori del
 * catalogo. Aprire una carta "Nuova" la segna come vista (`POST /api/collection/seen`): il segno
 * resta finché la finestra è aperta, poi sparisce dall'album.
 */
/** Telefono: la riga delle azioni ferma in fondo alla finestra mentre il resto scorre. */
const STICKY_ACTIONS =
  'max-sm:sticky max-sm:bottom-0 max-sm:z-10 max-sm:border-t max-sm:border-line-soft max-sm:bg-surface max-sm:backdrop-blur-sm'

export function CardDetail({ entry, index, total, onPrevious, onNext, recycle }: CardDetailProps) {
  const { card, owned, number } = entry
  const element = card.element
  const planet = card.planetStats
  const signName = SIGN_LABELS[card.sign]
  const planetName = card.planet ? PLANET_LABELS[card.planet] : null

  // Statistiche spiegate come sulla carta stampata (i bonus in campo li applica l'engine).
  const stats = printedStats(card)

  const detail = useCardDetail(card.id).data
  // I nomi dei pacchetti: dal Negozio, se è già in memoria o appena arriva
  const packs = useQuery({
    queryKey: [...SHOP_KEY, 'packs'],
    queryFn: ({ signal }) => request<ShopCatalog>('/shop/packs', { signal }),
    enabled: detail !== undefined,
    staleTime: 60_000,
  }).data?.packs
  const packName = (code: string) => packs?.find((p) => p.code === code)?.name ?? code

  // "Nuova": si segna vista all'apertura, ma il segno resta finché la finestra è aperta
  const markSeen = useMarkSeen()
  const [seenNow] = useState(() => new Set<number>())
  const isNew = (owned?.isNew ?? false) || seenNow.has(card.id)
  useEffect(() => {
    // Una volta sola per carta, anche se la finestra si ridisegna prima che l'album si aggiorni
    if (!owned?.isNew || seenNow.has(card.id)) return
    seenNow.add(card.id)
    markSeen(card.id)
  }, [card.id, owned?.isNew, markSeen, seenNow])

  const beats = asElement(detail?.element.beats) ?? ELEMENT_BEATS[element]
  const beaten = asElement(detail?.element.beatenBy) ?? beatenBy(element)
  const abilityOf = (detail && ABILITY_ELEMENT[detail.element.ability]) ?? element
  const quantity = detail ? detail.owned.quantity : (owned?.quantity ?? 0)
  const inDeck = detail ? detail.owned.inDeck : (owned?.inDeck ?? false)
  const recyclable = detail
    ? recycle && {
        ...recycle,
        copies: detail.owned.recyclableCopies,
        value: detail.owned.recycleValueEach,
      }
    : recycle

  // Il Cielo con cui giochi: chi occupa la casella di questa carta. "Usa nel Cielo" porta al Cielo
  // con la carta già nella casella, da salvare: niente cambia senza che il giocatore lo veda.
  const sky = useMyDeck()
  const slot = card.type === 'ASCENDANT' ? 'ASCENDANT' : card.planet
  const holder = sky.deck?.cards.find((c) =>
    slot === 'ASCENDANT' ? c.type === 'ASCENDANT' : c.type !== 'ASCENDANT' && c.planet === slot,
  )
  const inActiveSky = holder?.id === card.id
  const skyLine = !sky.deck
    ? inDeck && COPY.inDeck
    : inActiveSky
      ? COPY.inActiveSky(sky.deck.name)
      : slot && quantity > 0
        ? holder
          ? COPY.slotHolder(sky.deck.name, SLOT_WITH_ARTICLE[slot], holder.name)
          : COPY.slotEmpty(sky.deck.name, SLOT_WITH_ARTICLE[slot])
        : inDeck && COPY.inOtherSky
  // Il Cielo non si è potuto leggere: il pulsante resta, la pagina del Cielo dirà com'è
  const canUseInSky = quantity > 0 && slot !== null && !inActiveSky && !sky.loading
  const canRecycle = !!recyclable && recyclable.copies > 0

  // "Proponi in scambio": solo con copie scambiabili; se la carta è tua ma bloccata, il motivo
  const canPropose = (owned?.tradableCopies ?? 0) > 0
  const notTradable =
    owned && !canPropose
      ? owned.starter && card.planet === 'SOLE'
        ? COPY.notTradable.starter
        : inDeck
          ? COPY.notTradable.inDeck
          : COPY.notTradable.other
      : null
  // Scelta dell'amico nella stessa finestra; passando a un'altra carta si torna al dettaglio
  const [proposing, setProposing] = useState<number | null>(null)
  if (proposing === card.id)
    return <TradeFriendPicker card={card} onBack={() => setProposing(null)} />

  return (
    <div className="grid gap-8 px-5 py-8 md:grid-cols-[minmax(0,17rem)_1fr] md:items-start md:px-12 md:py-10">
      <div className="flex flex-col items-center gap-4">
        <GameCard
          size="fluid"
          imageUrl={card.imageUrl}
          label={card.name}
          missing={!owned}
          missingLabel={number}
          aura={card.tier}
          isNew={isNew}
          copies={owned?.quantity ?? 1}
          className="max-w-[12rem] sm:max-w-[17rem]"
        />
        <div className="flex items-center gap-4">
          <button
            type="button"
            onClick={onPrevious}
            disabled={index <= 0}
            aria-label={COPY.previous}
            className="cursor-pointer rounded-full border-0 bg-transparent p-0 disabled:cursor-default disabled:opacity-40"
          >
            <Medallion size={36}>
              <Icon name="indietro" size={16} className="text-gold-bright" />
            </Medallion>
          </button>
          <span className="text-text tabular-nums type-meta-strong">
            {index + 1} / {total}
          </span>
          <button
            type="button"
            onClick={onNext}
            disabled={index >= total - 1}
            aria-label={COPY.next}
            className="cursor-pointer rounded-full border-0 bg-transparent p-0 disabled:cursor-default disabled:opacity-40"
          >
            <Medallion size={36}>
              <Icon name="avanti" size={16} className="text-gold-bright" />
            </Medallion>
          </button>
        </div>
      </div>

      <div className="flex flex-col gap-5">
        <div className="flex flex-col gap-2 pr-12">
          <p
            className={`flex items-center gap-2 type-eyebrow tracking-[0.12em] uppercase ${TIER_TEXT[card.tier]}`}
          >
            <span aria-hidden="true" className="size-2 rotate-45 bg-current" />
            {TIER_LABELS[card.tier]}
            {card.house && ` · Casa ${card.house}`}
            <span className="text-text-muted">· {number}</span>
          </p>
          <h2 className="text-text type-h1-m xl:type-h1">{card.name}</h2>
        </div>

        {card.type === 'CREATURE' && (
          <div className="flex flex-wrap gap-x-8 gap-y-4">
            <Stat kind="atk" value={stats.atk.value} parts={stats.atk.parts} />
            <Stat kind="def" value={stats.def.value} parts={stats.def.parts} />
          </div>
        )}

        <div className="grid gap-3 sm:grid-cols-3">
          {planet && planetName && (
            <Block title={COPY.planet} name={planetName}>
              {TIER_LABELS[card.tier]}: {signed(planet.atk)} ATK, {signed(planet.def)} DEF
            </Block>
          )}
          <Block title={COPY.sign} name={`${signName} · ${ELEMENT_LABELS[element]}`}>
            Batte {ELEMENT_WITH_ARTICLE[beats]}, perde contro {ELEMENT_WITH_ARTICLE[beaten]}.{' '}
            {ELEMENT_ABILITY[abilityOf]}
          </Block>
          {card.type === 'CREATURE' && card.house && (
            <Block title={COPY.house} name={`Casa ${card.house}`}>
              +2 DEF quando entra in campo.
            </Block>
          )}
          {card.type === 'ASCENDANT' && (
            <Block title={COPY.ascendant} name={signName}>
              {/* Come l'engine (AscendantAbility): solo le carte dello stesso segno */}
              +1 ATK quando attaccano le carte {ofSign(card.sign)} del tuo Cielo.
            </Block>
          )}
        </div>

        <div className="flex flex-col gap-1.5 border-t border-line-thin pt-4 text-text-soft type-meta">
          <p className="flex flex-wrap items-center gap-x-2">
            <Icon name="collezione" size={16} className="text-gold" />
            <span>{quantity > 0 ? COPY.owned(quantity) : COPY.missing}</span>
            {isNew && <span>{COPY.isNew}</span>}
          </p>
          {skyLine && (
            <p className="flex flex-wrap items-center gap-x-2">
              <Icon name="mazzo" size={16} className="text-gold" />
              <span>{skyLine}</span>
            </p>
          )}
        </div>

        {detail && (
          <p className="flex flex-wrap items-baseline gap-x-2 text-text-soft type-meta">
            <Icon name="pacchetto" size={16} className="shrink-0 self-center text-gold" />
            <span className="type-eyebrow tracking-[0.12em] text-gold uppercase">
              {COPY.howToObtain}
            </span>
            {detail.howToObtain.packs.length === 0 ? (
              <span>{COPY.notInPacks}</span>
            ) : (
              <span>
                {COPY.inPacks(detail.howToObtain.packs.map(packName).join(', '))}
                {detail.howToObtain.starOdds !== null &&
                  ` (${COPY.starOdds(
                    card.tier === 'ASCENDANT' ? 'un Ascendente' : TIER_LABELS[card.tier],
                    Math.round(detail.howToObtain.starOdds * 100),
                  )})`}
                , {COPY.orTrades}
              </span>
            )}
          </p>
        )}

        {(canUseInSky || canPropose || notTradable || canRecycle) && (
          // Telefono: le azioni restano ferme in fondo alla finestra, sotto il pollice
          <div
            className={`flex flex-wrap items-center gap-3 border-t border-line-thin pt-4 max-sm:-mx-1 max-sm:px-1 max-sm:pb-3 ${STICKY_ACTIONS}`}
          >
            {canUseInSky && (
              <GoldLink to={skyWithCardPath(card.id)} className="w-52 max-sm:flex-1">
                {COPY.useInSky}
              </GoldLink>
            )}
            {canPropose ? (
              <SecondaryButton onClick={() => setProposing(card.id)} className="w-60 max-sm:flex-1">
                {COPY.proposeInTrade}
              </SecondaryButton>
            ) : (
              notTradable && (
                <span className="flex items-center gap-1.5 text-text-muted type-meta">
                  <Icon name="non-scambiabile" size={16} className="shrink-0" />
                  {notTradable}
                </span>
              )
            )}
            {canRecycle && recyclable && (
              <span className="ml-auto">
                <TertiaryButton icon="ricicla" onClick={recyclable.onRecycle}>
                  Ricicla +{recyclable.value}
                </TertiaryButton>
              </span>
            )}
          </div>
        )}
      </div>
    </div>
  )
}
