import { useState } from 'react'
import { Link } from 'react-router'
import { PATHS, newTradePath } from '@/app/paths'
import { GameCard } from '@/components/game/GameCard'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { FormAlert } from '@/components/ui/FormAlert'
import { Icon } from '@/components/ui/Icon'
import { SearchField } from '@/components/ui/SearchField'
import { TertiaryLink } from '@/components/ui/TertiaryButton'
import type { PlayerRef } from '@/domain/game'
import { useCatalog } from '@/features/cards/queries'
import { useChallenges } from '@/features/challenges/queries'
import { useCollection } from '@/features/collection/queries'
import { usePlayerSearch } from '@/features/players/hooks/usePlayerSearch'
import type { TradeTableState } from '@/features/trades/components/TradeRow'
import { TRADES_COPY } from '@/features/trades/messages'
import { useTrades } from '@/features/trades/queries'
import { myTableCards, tradableCopiesCount, tradePartners } from '@/features/trades/tradable'

/** Id del campo di ricerca: "Proponi uno scambio" ci porta il cursore. */
export const TRADE_SEARCH_ID = 'scambia-con-cerca'

/** Stato che apre il tavolo con il giocatore scelto e i due lati vuoti. */
const withPlayer = (player: PlayerRef): TradeTableState => ({
  draft: { counterpart: player, give: [], receive: [] },
})

/** Una riga del pannello: giocatore, nota e "Proponi" (oppure "In attesa" se c'è già una proposta). */
function PartnerRow({
  player,
  note,
  pending,
}: {
  player: PlayerRef
  note?: string
  pending?: boolean
}) {
  return (
    <li className="flex items-center gap-3 border-t border-line-soft py-3">
      <PlayerAvatar player={player} size={40} />
      <span className="flex min-w-0 flex-1 flex-col">
        <span className="truncate text-text type-body-strong">{player.nickname}</span>
        {note && <span className="text-text-muted type-meta">{note}</span>}
      </span>
      {pending ? (
        <Link
          to={PATHS.tradesSent}
          className="flex items-center gap-1.5 whitespace-nowrap text-text-muted no-underline type-meta-strong hover:text-text"
        >
          <Icon name="scadenza" size={16} />
          {TRADES_COPY.pendingWith} ›
        </Link>
      ) : (
        <TertiaryLink
          to={newTradePath(player.id)}
          state={withPlayer(player)}
          icon="scambi"
          aria-label={`Proponi uno scambio a ${player.nickname}`}
        >
          {TRADES_COPY.proposeTo}
        </TertiaryLink>
      )}
    </li>
  )
}

/**
 * "Scambia con" (tavole Scambi, colonna destra): è da qui che parte uno scambio. In cima le tue
 * copie da scambiare; poi la ricerca, che cerca qui stesso (i risultati prendono il posto dei
 * giocatori recenti) senza cambiare pagina; "Proponi" apre il tavolo con il giocatore già scelto.
 * La lista scorre dentro il pannello. Il gruppo della tavola arriva con gli amici (§10).
 */
export function TradeWithPanel() {
  const collection = useCollection()
  const catalog = useCatalog()
  const trades = [...useTrades('RECEIVED'), ...useTrades('SENT'), ...useTrades('CLOSED')]
  const challenges = [...useChallenges('TO_PLAY'), ...useChallenges('SENT')]
  const [query, setQuery] = useState('')
  const search = usePlayerSearch(query)
  const copies = tradableCopiesCount(collection)
  const preview = myTableCards(collection, catalog, true)
    .filter(({ owned }) => owned.tradableCopies > 0)
    .slice(0, 5)
  const partners = tradePartners(trades, challenges, 20)

  const header = (
    <>
      <div className="mt-4 flex items-center gap-3">
        {preview.length > 0 && (
          <span className="flex gap-1" aria-hidden="true">
            {preview.map(({ card }) => (
              <GameCard key={card.id} size="xs" imageUrl={card.imageUrl} label={card.name} />
            ))}
          </span>
        )}
        <span className="flex min-w-0 flex-col">
          <span className="text-text type-body-strong">
            {copies > 0 ? TRADES_COPY.myCopies(copies) : TRADES_COPY.noCopies}
          </span>
          <span className="text-text-muted type-meta">
            {copies > 0 ? TRADES_COPY.myCopiesHint : TRADES_COPY.noCopiesHint}
          </span>
        </span>
      </div>
      <SearchField
        id={TRADE_SEARCH_ID}
        label={TRADES_COPY.search}
        placeholder={TRADES_COPY.search}
        value={query}
        onChange={(event) => setQuery(event.target.value)}
        className="mt-4"
      />
      {query.trim() && !search.active && (
        <p className="mt-2 text-text-muted type-meta">Scrivi almeno 3 lettere.</p>
      )}
      {search.active && search.failed && (
        <div className="mt-2">
          <FormAlert>La ricerca non risponde: riprova tra poco.</FormAlert>
        </div>
      )}
      {(search.active || partners.length > 0) && (
        <p className="mt-4 type-eyebrow tracking-[0.1em] text-gold uppercase">
          {search.active ? 'Risultati' : TRADES_COPY.recentPlayers}
        </p>
      )}
    </>
  )

  return (
    <ScrollPanel title={TRADES_COPY.tradeWith} header={header}>
      {search.active ? (
        search.results.length > 0 ? (
          search.results.map(({ player }) => <PartnerRow key={player.id} player={player} />)
        ) : (
          !search.searching && (
            <li className="py-3 text-text-muted type-meta">Nessun giocatore con questo nome.</li>
          )
        )
      ) : partners.length > 0 ? (
        partners.map(({ player, pendingTrade, note }) => (
          <PartnerRow key={player.id} player={player} note={note} pending={!!pendingTrade} />
        ))
      ) : (
        <li className="py-3 text-text-muted type-meta">
          Cerca un giocatore per nome per proporgli uno scambio.
        </li>
      )}
    </ScrollPanel>
  )
}
