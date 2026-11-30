import { useMemo, useState, type ReactNode } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router'
import { PATHS } from '@/app/paths'
import { GameCard } from '@/components/game/GameCard'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { TilePanel } from '@/components/panels/TilePanel'
import { LoadingConstellation } from '@/components/progress/LoadingConstellation'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { LineTitle } from '@/components/ui/LineTitle'
import { SearchField } from '@/components/ui/SearchField'
import { SecondaryLink } from '@/components/ui/SecondaryButton'
import { SelectField } from '@/components/ui/SelectField'
import { Switch } from '@/components/ui/Switch'
import type { Element, PlayerRef, Tier } from '@/domain/game'
import { ELEMENT_LABELS, TIER_LABELS } from '@/domain/labels'
import { useCatalog, type Catalog } from '@/features/cards/queries'
import type { CardDefinition } from '@/features/cards/types'
import { OpponentList } from '@/features/challenges/components/OpponentList'
import { useChallenges } from '@/features/challenges/queries'
import { useCollection } from '@/features/collection/queries'
import type { Collection } from '@/features/collection/types'
import { SKY_ELEMENTS } from '@/features/decks/sky'
import { usePlayerSearch } from '@/features/players/hooks/usePlayerSearch'
import { createTrade, declineTrade } from '@/features/trades/api'
import { CardSlot } from '@/features/trades/components/CardSlot'
import type { TradeTableState } from '@/features/trades/components/TradeRow'
import type { TradeSentState } from '@/features/trades/pages/TradesSentPage'
import { TRADES_COPY } from '@/features/trades/messages'
import { refreshTrades, theirTradableCardsQuery, useTrades } from '@/features/trades/queries'
import { myTableCards, sideCount, tierSummary, tradePartners } from '@/features/trades/tradable'
import type { TradeCard } from '@/features/trades/types'
import { ApiError } from '@/lib/http'

/** Da 1 a 5 carte per lato (regolamento, contratto API §9). */
const MAX_PER_SIDE = 5

/** Rarità nei filtri, dalla più comune. */
const TIERS: Tier[] = ['COMMON', 'RARE', 'EPIC', 'LEGENDARY', 'ASCENDANT']

/** Un lato del tavolo: carta → copie scelte. */
type Side = ReadonlyMap<number, number>

const toSide = (cards: TradeCard[] = []): Side =>
  new Map(cards.map(({ cardId, quantity }) => [cardId, quantity]))
const toCards = (side: Side): TradeCard[] =>
  [...side].map(([cardId, quantity]) => ({ cardId, quantity }))

/** Filtri di una griglia: elemento e rarità. */
interface Filters {
  element: Element | 'ALL'
  tier: Tier | 'ALL'
}

const matches = (card: CardDefinition, { element, tier }: Filters) =>
  (element === 'ALL' || card.element === element) && (tier === 'ALL' || card.tier === tier)

/** Testo dell'errore dell'invio, per il giocatore. */
function sendError(error: unknown, who: string): string {
  if (!(error instanceof ApiError)) return TRADES_COPY.actionFailed
  switch (error.code) {
    case 'CARD_NOT_TRADABLE':
      return 'Una delle tue carte non si può più scambiare: è nel Cielo o è il Sole del primo cielo.'
    case 'NOT_ENOUGH_COPIES':
      return `Le copie sono cambiate nel frattempo: tu o ${who} non ne avete più abbastanza. Ricontrolla il tavolo.`
    case 'TRADE_SIZE':
      return 'Servono da 1 a 5 carte per lato.'
    case 'NOT_FRIENDS':
      return `Puoi proporre scambi solo agli amici, e ${who} non lo è.`
    default:
      return error.isNetworkError
        ? 'Il server non risponde: riprova tra poco.'
        : TRADES_COPY.actionFailed
  }
}

/**
 * Nuovo scambio (tavole Scambi-Tavolo e Scambi-Tavolo-Vuoto). Prima con chi, poi cosa: si arriva
 * di solito con il giocatore già scelto ("Proponi" nel pannello "Scambia con"); se no, il primo
 * passo è sceglierlo. Poi il tavolo, in uno schermo: DAI a sinistra e RICEVI a destra, ognuno
 * con i suoi cinque posti e i filtri fermi in cima e le carte che scorrono dentro il pannello;
 * sotto, la barra con cosa manca per inviare oppure cosa succede dopo, e "Invia la proposta"
 * (nessuna conferma in più: le conseguenze sono scritte qui). Su telefono i due lati sono schede.
 *
 * Arriva già compilato da "Riproponi", "Rifai" e "Controproponi" (stato della navigazione).
 */
export function NewTradePage() {
  const location = useLocation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [params] = useSearchParams()
  const catalog = useCatalog()
  const collection = useCollection()
  const trades = [...useTrades('RECEIVED'), ...useTrades('SENT'), ...useTrades('CLOSED')]
  const challenges = [...useChallenges('TO_PLAY'), ...useChallenges('SENT')]
  const partners = tradePartners(trades, challenges, 20)

  const initial = location.state as TradeTableState | null
  const [counterpart, setCounterpart] = useState<PlayerRef | null>(() => {
    if (initial?.draft) return initial.draft.counterpart
    const id = Number(params.get('con'))
    return partners.find((p) => p.player.id === id)?.player ?? null
  })
  const [give, setGive] = useState<Side>(() => toSide(initial?.draft.give))
  const [receive, setReceive] = useState<Side>(() => toSide(initial?.draft.receive))
  const [mobileSide, setMobileSide] = useState<'give' | 'receive'>('give')
  const [sending, setSending] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const giveCount = sideCount(toCards(give))
  const receiveCount = sideCount(toCards(receive))

  function choose(player: PlayerRef) {
    setCounterpart(player)
    setReceive(new Map())
    setError(null)
  }

  function toggle(side: 'give' | 'receive', cardId: number) {
    const [current, set, count] =
      side === 'give' ? [give, setGive, giveCount] : [receive, setReceive, receiveCount]
    const next = new Map(current)
    if (next.has(cardId)) next.delete(cardId)
    else if (count < MAX_PER_SIDE) next.set(cardId, 1)
    set(next)
    setError(null)
  }

  const missing = [
    giveCount === 0 && 'almeno 1 carta da dare',
    receiveCount === 0 && 'almeno 1 carta da ricevere',
  ].filter((item): item is string => !!item)

  async function send() {
    if (!counterpart || missing.length > 0) return
    setSending(true)
    setError(null)
    try {
      await createTrade(counterpart.id, toCards(give), toCards(receive))
      // Controproposta: la proposta ricevuta si rifiuta solo quando la nuova è partita.
      if (initial?.replaces) await declineTrade(initial.replaces).catch(() => undefined)
      await refreshTrades(queryClient)
      const state: TradeSentState = { sentTo: counterpart.nickname }
      navigate(PATHS.tradesSent, { state })
    } catch (err) {
      setError(sendError(err, counterpart.nickname))
      setSending(false)
    }
  }

  const back = (
    <Link
      to={PATHS.trades}
      className="inline-flex shrink-0 items-center gap-1 self-start text-gold-bright no-underline type-meta-strong hover:underline"
    >
      <Icon name="indietro" size={14} />
      {TRADES_COPY.title}
    </Link>
  )

  // Primo passo: con chi
  if (!counterpart) {
    return (
      <main className="mx-auto flex h-dvh w-full max-w-[40rem] flex-col px-4 pt-6 pb-6">
        <title>Nuovo scambio · Zodiax Arena</title>
        <PorticoBackdrop />
        {back}
        <h1 className="mt-3 shrink-0 text-text type-h1-m xl:type-h1">Con chi vuoi scambiare?</h1>
        <p className="mt-1 shrink-0 text-text-muted type-body">
          Poi sceglierai le carte: da 1 a 5 per lato.
        </p>
        <PlayerPicker partners={partners.map((p) => p.player)} onChoose={choose} />
      </main>
    )
  }

  return (
    <main className="mx-auto flex h-dvh w-full max-w-[90rem] flex-col px-4 pt-5 pb-4 xl:px-8">
      <title>Nuovo scambio · Zodiax Arena</title>
      <PorticoBackdrop />
      {back}
      <header className="mt-2 flex shrink-0 flex-wrap items-center gap-x-6 gap-y-2">
        <h1 className="text-text type-h1-m xl:type-h1">Nuovo scambio</h1>
        <span className="flex items-center gap-2 text-text type-body">
          con
          <PlayerAvatar player={counterpart} size={32} />
          <b>{counterpart.nickname}</b>
          <button
            type="button"
            onClick={() => {
              setCounterpart(null)
              setReceive(new Map())
            }}
            className="cursor-pointer border-0 bg-transparent p-0 text-gold-bright type-meta-strong hover:underline"
          >
            Cambia
          </button>
        </span>
        <span className="text-text-muted type-meta">da 1 a 5 carte per lato</span>
      </header>

      {/* Telefono: i due lati sono schede, con il conto sempre visibile */}
      <div
        role="tablist"
        aria-label="Lati dello scambio"
        className="mt-3 flex shrink-0 gap-2 xl:hidden"
      >
        {(
          [
            ['give', TRADES_COPY.give, giveCount],
            ['receive', TRADES_COPY.receive, receiveCount],
          ] as const
        ).map(([key, label, count]) => (
          <button
            key={key}
            type="button"
            role="tab"
            aria-selected={mobileSide === key}
            onClick={() => setMobileSide(key)}
            className={`h-9 flex-1 cursor-pointer rounded-pill border-0 uppercase type-meta-strong ${
              mobileSide === key
                ? 'bg-surface-3 text-gold-bright inset-ring inset-ring-gold/60'
                : 'bg-transparent text-text-muted inset-ring inset-ring-line-soft'
            }`}
          >
            {label} {count}/{MAX_PER_SIDE}
          </button>
        ))}
      </div>

      <div className="mt-3 grid min-h-0 flex-1 gap-6 xl:mt-4 xl:grid-cols-[minmax(0,1fr)_auto_minmax(0,1fr)]">
        <div className={`min-h-0 ${mobileSide === 'give' ? 'flex' : 'hidden'} flex-col xl:flex`}>
          <MySide
            side={give}
            count={giveCount}
            catalog={catalog}
            collection={collection}
            onToggle={(id) => toggle('give', id)}
          />
        </div>

        <div aria-hidden="true" className="hidden flex-col items-center pt-24 xl:flex">
          <span className="h-12 w-px bg-line-soft" />
          <span className="flex size-14 items-center justify-center rounded-full bg-bg-deep/70 text-gold-bright inset-ring inset-ring-gold/50">
            <Icon name="scambi" size={24} />
          </span>
          <span className="h-12 w-px bg-line-soft" />
        </div>

        <div className={`min-h-0 ${mobileSide === 'receive' ? 'flex' : 'hidden'} flex-col xl:flex`}>
          <TheirSide
            player={counterpart}
            side={receive}
            count={receiveCount}
            catalog={catalog}
            onToggle={(id) => toggle('receive', id)}
          />
        </div>
      </div>

      <TilePanel className="mt-4 shrink-0">
        <div className="flex flex-wrap items-center gap-x-6 gap-y-3 px-6 py-4">
          <div className="min-w-0 flex-1" aria-live="polite">
            {missing.length > 0 ? (
              <>
                <p className="text-text type-body-strong">Per inviare la proposta mancano:</p>
                <p className="text-text-muted type-meta">{missing.join(' · ')}</p>
              </>
            ) : (
              <>
                <p className="text-text type-body">
                  {counterpart.nickname} riceverà la proposta e potrà accettarla o rifiutarla.
                </p>
                <p className="flex items-center gap-1.5 text-text-muted type-meta">
                  <Icon name="info" size={14} className="shrink-0" />
                  Le carte restano tue finché {counterpart.nickname} non accetta; se nel frattempo
                  ne cedi una, la proposta non sarà più valida.
                </p>
              </>
            )}
            {error && (
              <div className="mt-2">
                <FormAlert>{error}</FormAlert>
              </div>
            )}
          </div>
          <span className="flex gap-3 max-sm:w-full">
            <SecondaryLink to={PATHS.trades} className="w-40 max-sm:flex-1">
              Annulla
            </SecondaryLink>
            <GoldButton
              onClick={send}
              disabled={missing.length > 0}
              busy={sending}
              className="w-60 max-sm:flex-1"
            >
              {/* Su telefono la metà della barra non basta per il testo intero */}
              <span className="sm:hidden">Invia</span>
              <span className="max-sm:hidden">Invia la proposta</span>
            </GoldButton>
          </span>
        </div>
      </TilePanel>
    </main>
  )
}

/**
 * Un lato del tavolo in un pannello: fermi in cima titolo, composizione, i cinque posti, cosa
 * fare e i filtri; sotto, le carte, che scorrono dentro il pannello.
 */
function SidePanel({
  title,
  subtitle,
  side,
  count,
  catalog,
  onToggle,
  hint,
  filters,
  children,
}: {
  title: string
  subtitle: string
  side: Side
  count: number
  catalog: Catalog
  onToggle: (cardId: number) => void
  hint: string
  filters: ReactNode
  children: ReactNode
}) {
  const chosen = [...side]
  const guide =
    count === 0
      ? hint
      : count === MAX_PER_SIDE
        ? 'Il lato è pieno: tocca una carta sul tavolo per toglierla.'
        : 'Tocca una carta sul tavolo per toglierla.'
  return (
    <TilePanel glass aria-label={title} className="tile-panel--scroll flex min-h-0 flex-1 flex-col">
      <div className="flex min-h-0 flex-1 flex-col gap-3 px-5 pt-4">
        <div className="flex shrink-0 flex-wrap items-end justify-between gap-x-4 gap-y-1">
          <span className="flex flex-col">
            <LineTitle textClassName="type-h2">{title}</LineTitle>
            <span className="text-text-muted type-meta">{subtitle}</span>
          </span>
          <span className="flex items-center gap-4 text-text-muted type-meta">
            {tierSummary(toCards(side), catalog).map(({ tier, text }) => (
              <span key={tier}>{text}</span>
            ))}
            <span className="text-text type-body-strong">
              {count} di {MAX_PER_SIDE}
            </span>
          </span>
        </div>
        <ul
          className="grid max-w-[34rem] shrink-0 grid-cols-5 gap-2 [@media(max-height:50rem)]:max-w-[24rem]"
          aria-label={`Sul tavolo: ${title}`}
        >
          {Array.from({ length: MAX_PER_SIDE }, (_, i) => {
            const entry = chosen[i]
            const card = entry && catalog.byId.get(entry[0])
            return (
              <li key={entry ? entry[0] : `vuoto-${i}`}>
                {card ? (
                  <GameCard
                    size="fluid"
                    imageUrl={card.imageUrl}
                    label={`${card.name}, togli dal tavolo`}
                    copies={entry[1]}
                    onSelect={() => onToggle(card.id)}
                  />
                ) : (
                  <CardSlot fluid />
                )}
              </li>
            )
          })}
        </ul>
        <p className="flex shrink-0 items-center gap-1.5 text-text-muted type-meta">
          <Icon name="info" size={14} className="shrink-0" />
          {guide}
        </p>
        <div className="shrink-0">{filters}</div>
        {/* Le carte scorrono qui dentro; in alto c'è spazio per il fermaglio della carta scelta */}
        <div className="-mr-3 min-h-0 flex-1 overflow-y-auto overscroll-contain pt-3 pr-3 pb-5">
          {children}
        </div>
      </div>
    </TilePanel>
  )
}

/** Filtri di una griglia: interruttore dell'ordine, elemento e rarità (tavola Scambi-Tavolo). */
function FilterBar({
  toggleLabel,
  toggled,
  onToggled,
  filters,
  onFilters,
}: {
  toggleLabel: string
  toggled: boolean
  onToggled: (value: boolean) => void
  filters: Filters
  onFilters: (filters: Filters) => void
}) {
  return (
    <div className="flex flex-wrap items-center gap-3">
      <Switch checked={toggled} onChange={onToggled}>
        {toggleLabel}
      </Switch>
      <SelectField
        variant="filter"
        label="Elemento"
        placeholder="Elemento"
        value={filters.element}
        onChange={(e) => onFilters({ ...filters, element: e.target.value as Element | 'ALL' })}
        options={[
          { value: 'ALL', label: 'Tutti' },
          ...SKY_ELEMENTS.map((el) => ({ value: el, label: ELEMENT_LABELS[el] })),
        ]}
      />
      <SelectField
        variant="filter"
        label="Rarità"
        placeholder="Rarità"
        value={filters.tier}
        onChange={(e) => onFilters({ ...filters, tier: e.target.value as Tier | 'ALL' })}
        options={[
          { value: 'ALL', label: 'Tutte' },
          ...TIERS.map((tier) => ({ value: tier, label: TIER_LABELS[tier] })),
        ]}
      />
    </div>
  )
}

/**
 * DAI: le mie carte. Si scelgono solo le copie scambiabili; le altre restano visibili, spente,
 * con il motivo ("Nel Cielo", "Primo cielo"). Quelle già in un'altra proposta si possono offrire
 * ("In scambio": la prima accettata rende le altre non più valide).
 */
function MySide({
  side,
  count,
  catalog,
  collection,
  onToggle,
}: {
  side: Side
  count: number
  catalog: Catalog
  collection: Collection
  onToggle: (cardId: number) => void
}) {
  const [duplicatesFirst, setDuplicatesFirst] = useState(true)
  const [filters, setFilters] = useState<Filters>({ element: 'ALL', tier: 'ALL' })
  const cards = useMemo(
    () =>
      myTableCards(collection, catalog, duplicatesFirst).filter((c) => matches(c.card, filters)),
    [collection, catalog, duplicatesFirst, filters],
  )

  return (
    <SidePanel
      title={TRADES_COPY.give}
      subtitle="le tue copie scambiabili"
      side={side}
      count={count}
      catalog={catalog}
      onToggle={onToggle}
      hint="Tocca una tua carta qui sotto per metterla sul tavolo."
      filters={
        <FilterBar
          toggleLabel="Doppioni prima"
          toggled={duplicatesFirst}
          onToggled={setDuplicatesFirst}
          filters={filters}
          onFilters={setFilters}
        />
      }
    >
      {cards.length === 0 ? (
        <p className="text-text-muted type-body">Nessuna tua carta con questi filtri.</p>
      ) : (
        <ul className="grid grid-cols-3 gap-3 sm:grid-cols-5">
          {cards.map(({ card, owned }) => {
            const tradable = owned.tradableCopies > 0
            const chosen = side.has(card.id)
            const tag = !tradable
              ? owned.starter
                ? { text: 'Primo cielo', icon: 'bloccato' as const }
                : owned.inDeck
                  ? { text: 'Nel Cielo', icon: 'mazzo' as const }
                  : { text: 'Non scambiabile', icon: 'non-scambiabile' as const }
              : owned.inOpenTrade
                ? { text: 'In scambio', icon: 'scambi' as const }
                : undefined
            return (
              <li key={card.id}>
                <GameCard
                  size="fluid"
                  imageUrl={card.imageUrl}
                  label={card.name}
                  aura={card.tier}
                  copies={owned.quantity}
                  tag={tag}
                  dimmed={!tradable}
                  selected={chosen}
                  onSelect={
                    tradable && (chosen || count < MAX_PER_SIDE)
                      ? () => onToggle(card.id)
                      : undefined
                  }
                />
              </li>
            )
          })}
        </ul>
      )}
    </SidePanel>
  )
}

/**
 * RICEVI: le carte scambiabili dell'altro giocatore, quelle che ti mancano in cima con
 * "Ti manca".
 */
function TheirSide({
  player,
  side,
  count,
  catalog,
  onToggle,
}: {
  player: PlayerRef
  side: Side
  count: number
  catalog: Catalog
  onToggle: (cardId: number) => void
}) {
  const tradable = useQuery(theirTradableCardsQuery(player.id))
  const [missingFirst, setMissingFirst] = useState(true)
  const [filters, setFilters] = useState<Filters>({ element: 'ALL', tier: 'ALL' })
  const cards = useMemo(() => {
    const list = (tradable.data ?? [])
      .map((entry) => ({ entry, card: catalog.byId.get(entry.cardId) }))
      .filter((c): c is { entry: (typeof c)['entry']; card: CardDefinition } => !!c.card)
      .filter((c) => matches(c.card, filters))
    return list.sort(
      (a, b) =>
        (missingFirst ? Number(b.entry.missingForMe) - Number(a.entry.missingForMe) : 0) ||
        a.card.id - b.card.id,
    )
  }, [tradable.data, catalog, filters, missingFirst])

  return (
    <SidePanel
      title={TRADES_COPY.receive}
      subtitle={`da ${player.nickname} · le sue carte scambiabili`}
      side={side}
      count={count}
      catalog={catalog}
      onToggle={onToggle}
      hint={`Tocca una carta di ${player.nickname} qui sotto per chiederla.`}
      filters={
        <FilterBar
          toggleLabel="Ti mancano prima"
          toggled={missingFirst}
          onToggled={setMissingFirst}
          filters={filters}
          onFilters={setFilters}
        />
      }
    >
      {tradable.isPending ? (
        <div className="flex justify-center py-8">
          <LoadingConstellation />
        </div>
      ) : tradable.isError ? (
        <FormAlert>Non riesco a vedere le carte di {player.nickname}: riprova tra poco.</FormAlert>
      ) : cards.length === 0 ? (
        <p className="text-text-muted type-body">
          {(tradable.data ?? []).length === 0
            ? `${player.nickname} non ha carte da scambiare in questo momento.`
            : 'Nessuna sua carta con questi filtri.'}
        </p>
      ) : (
        <ul className="grid grid-cols-3 gap-3 sm:grid-cols-5">
          {cards.map(({ entry, card }) => {
            const chosen = side.has(card.id)
            return (
              <li key={card.id}>
                <GameCard
                  size="fluid"
                  imageUrl={card.imageUrl}
                  label={card.name}
                  aura={card.tier}
                  copies={entry.tradableCopies}
                  tag={entry.missingForMe ? { text: 'Ti manca' } : undefined}
                  selected={chosen}
                  onSelect={chosen || count < MAX_PER_SIDE ? () => onToggle(card.id) : undefined}
                />
              </li>
            )
          })}
        </ul>
      )}
    </SidePanel>
  )
}

/**
 * Primo passo, se si arriva senza un giocatore: ricerca e giocatori recenti in un pannello che
 * scorre (tavola Scambi-Tavolo-Vuoto, colonna RICEVI).
 */
function PlayerPicker({
  partners,
  onChoose,
}: {
  partners: PlayerRef[]
  onChoose: (player: PlayerRef) => void
}) {
  const [query, setQuery] = useState('')
  const search = usePlayerSearch(query)
  return (
    <TilePanel glass className="tile-panel--scroll mt-5 flex min-h-0 flex-[0_1_auto] flex-col">
      <div className="flex min-h-0 flex-1 flex-col gap-4 px-6 pt-5 pb-3">
        <SearchField
          label={TRADES_COPY.search}
          placeholder={TRADES_COPY.search}
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          className="shrink-0"
        />
        {query.trim() && !search.active && (
          <p className="shrink-0 text-text-muted type-meta">Scrivi almeno 3 lettere.</p>
        )}
        <div className="-mr-3 min-h-0 flex-1 overflow-y-auto overscroll-contain pr-3">
          {search.active ? (
            search.failed ? (
              <FormAlert>La ricerca non risponde: riprova tra poco.</FormAlert>
            ) : search.results.length > 0 ? (
              <OpponentList
                title="Risultati"
                name="scambia-con"
                options={search.results.map(({ player }) => ({ player }))}
                selectedId={null}
                onSelect={onChoose}
              />
            ) : (
              !search.searching && (
                <p className="text-text-muted type-meta">Nessun giocatore con questo nome.</p>
              )
            )
          ) : (
            partners.length > 0 && (
              <OpponentList
                title={TRADES_COPY.recentPlayers}
                name="scambia-con"
                options={partners.map((player) => ({ player }))}
                selectedId={null}
                onSelect={onChoose}
              />
            )
          )}
        </div>
      </div>
    </TilePanel>
  )
}
