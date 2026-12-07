import { useState } from 'react'
import { Link } from 'react-router'
import { PATHS, newTradePath } from '@/app/paths'
import { GameCard } from '@/components/game/GameCard'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { Icon } from '@/components/ui/Icon'
import { SearchField } from '@/components/ui/SearchField'
import { TertiaryLink } from '@/components/ui/TertiaryButton'
import type { PlayerRef } from '@/domain/game'
import { useCatalog } from '@/features/cards/queries'
import { useCollection } from '@/features/collection/queries'
import { useFriends } from '@/features/friends/queries'
import type { TradeTableState } from '@/features/trades/components/TradeRow'
import { TRADES_COPY } from '@/features/trades/messages'
import { useTrades } from '@/features/trades/queries'
import { myTableCards, tradableCopiesCount } from '@/features/trades/tradable'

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
          className="hit-area relative flex items-center gap-1.5 whitespace-nowrap text-text-muted no-underline type-meta-strong hover:text-text"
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
 * copie da scambiare; poi i tuoi amici (gli scambi si fanno solo tra amici), con "Proponi" che apre
 * il tavolo con l'amico già scelto, oppure "In attesa" se c'è già una tua proposta. Il campo
 * filtra gli amici per nome, qui stesso. Senza amici il pannello porta alla pagina Amici. La
 * lista scorre dentro il pannello.
 *
 * `inSheet` (telefono e tablet, rev. 07/12): gli stessi contenuti senza il pannello, dentro il
 * foglio che apre «Proponi uno scambio».
 */
export function TradeWithPanel({ inSheet = false }: { inSheet?: boolean }) {
  const collection = useCollection()
  const catalog = useCatalog()
  const friends = useFriends()
  const sent = useTrades('SENT')
  const [query, setQuery] = useState('')
  const copies = tradableCopiesCount(collection)
  const preview = myTableCards(collection, catalog, true)
    .filter(({ owned }) => owned.tradableCopies > 0)
    .slice(0, 5)
  const waiting = new Set(sent.filter((t) => t.status === 'PENDING').map((t) => t.counterpart.id))
  const needle = query.trim().toLocaleLowerCase('it')
  const shown = needle
    ? friends.filter((f) => f.player.nickname.toLocaleLowerCase('it').includes(needle))
    : friends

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
      {friends.length > 0 && (
        <>
          <SearchField
            id={TRADE_SEARCH_ID}
            label={TRADES_COPY.search}
            placeholder={TRADES_COPY.search}
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            className="mt-4"
          />
          <p className="mt-4 type-eyebrow tracking-[0.1em] text-gold uppercase">
            {TRADES_COPY.friends}
          </p>
        </>
      )}
    </>
  )

  const rows =
    friends.length === 0 ? (
      <li className="flex flex-col items-start gap-1 py-4">
        <span className="text-text type-body-strong">{TRADES_COPY.noFriends}</span>
        <span className="text-text-soft type-body">{TRADES_COPY.noFriendsHint}</span>
        <Link
          to={PATHS.friends}
          className="hit-area relative mt-2 text-gold-bright no-underline type-meta-strong hover:text-text"
        >
          {TRADES_COPY.goToFriends} ›
        </Link>
      </li>
    ) : shown.length === 0 ? (
      <li className="py-3 text-text-muted type-meta">{TRADES_COPY.noFriendMatch}</li>
    ) : (
      shown.map(({ player }) => (
        <PartnerRow key={player.id} player={player} pending={waiting.has(player.id)} />
      ))
    )

  if (inSheet)
    return (
      <div className="flex flex-col px-5 pt-6 pb-4">
        <h2 className="pr-14 type-h3 tracking-[0.08em] text-text uppercase">
          {TRADES_COPY.tradeWith}
        </h2>
        {header}
        <ul className="mt-2">{rows}</ul>
      </div>
    )

  return (
    <ScrollPanel title={TRADES_COPY.tradeWith} header={header}>
      {rows}
    </ScrollPanel>
  )
}
