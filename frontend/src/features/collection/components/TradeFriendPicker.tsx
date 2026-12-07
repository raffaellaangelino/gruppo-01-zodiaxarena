import { useQuery } from '@tanstack/react-query'
import { useNavigate } from 'react-router'
import { PATHS, newTradePath } from '@/app/paths'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { SecondaryLink } from '@/components/ui/SecondaryButton'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import { Icon } from '@/components/ui/Icon'
import type { CardDefinition } from '@/features/cards/types'
import { COLLECTION_COPY } from '@/features/collection/messages'
import { friendsQuery } from '@/features/friends/queries'
import type { TradeTableState } from '@/features/trades/components/TradeRow'

const COPY = COLLECTION_COPY.detail.propose

/**
 * "Proponi in scambio" dal dettaglio della carta, nella stessa finestra: con chi? Gli scambi si fanno
 * solo tra amici, quindi l'elenco è quello degli amici; scelto l'amico si apre il tavolo dello scambio
 * con la carta già sul lato DAI (stesso stato di "Riproponi"). Cosa chiedere si sceglie sul tavolo.
 */
export function TradeFriendPicker({ card, onBack }: { card: CardDefinition; onBack: () => void }) {
  const navigate = useNavigate()
  // Non sospende: la finestra resta ferma mentre arrivano gli amici
  const friends = useQuery(friendsQuery)

  const propose = (friend: TradeTableState['draft']['counterpart']) => {
    const state: TradeTableState = {
      draft: { counterpart: friend, give: [{ cardId: card.id, quantity: 1 }], receive: [] },
    }
    navigate(newTradePath(friend.id), { state })
  }

  return (
    <div className="flex flex-col gap-5 px-5 py-8 md:px-12 md:py-10">
      <button
        type="button"
        onClick={onBack}
        className="hit-area relative inline-flex cursor-pointer items-center gap-1 self-start border-0 bg-transparent p-0 text-gold-bright type-meta-strong hover:underline"
      >
        <Icon name="indietro" size={14} />
        {card.name}
      </button>
      <div className="flex flex-col gap-2 pr-12">
        <h2 className="type-h2-m text-text md:type-h2">{COPY.title(card.name)}</h2>
        <p className="text-text-soft type-body">{COPY.text}</p>
      </div>

      {friends.isPending ? (
        <p className="text-text-muted type-meta" aria-busy="true">
          {COPY.loading}
        </p>
      ) : friends.isError ? (
        <p className="flex flex-wrap items-center gap-x-3 text-text-muted type-meta">
          {COPY.failed}
          <TertiaryButton onClick={() => void friends.refetch()}>{COPY.retry}</TertiaryButton>
        </p>
      ) : friends.data.length === 0 ? (
        <div className="flex flex-col items-start gap-3">
          <p className="text-text-soft type-body">{COPY.noFriends}</p>
          <SecondaryLink to={PATHS.friends} className="w-52">
            {COPY.findFriends}
          </SecondaryLink>
        </div>
      ) : (
        // Gli amici possono essere tanti: la lista scorre dentro la finestra
        <ul className="-mr-3 max-h-[min(24rem,50dvh)] overflow-y-auto overscroll-contain pr-3">
          {friends.data.map(({ player }) => (
            <li
              key={player.id}
              className="relative flex items-center gap-3 border-t border-line-soft py-3 first:border-t-0"
            >
              <PlayerAvatar player={player} size={40} />
              <span className="min-w-0 flex-1 truncate text-text type-body-strong">
                {player.nickname}
              </span>
              <TertiaryButton
                icon="scambi"
                onClick={() => propose(player)}
                aria-label={COPY.proposeTo(card.name, player.nickname)}
              >
                {COPY.propose}
              </TertiaryButton>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
