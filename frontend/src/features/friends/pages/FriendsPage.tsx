import { useState } from 'react'
import { newChallengePath, newTradePath } from '@/app/paths'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { FormAlert } from '@/components/ui/FormAlert'
import { Icon } from '@/components/ui/Icon'
import { SearchField } from '@/components/ui/SearchField'
import { TertiaryLink } from '@/components/ui/TertiaryButton'
import type { PlayerRef } from '@/domain/game'
import { useChallenges } from '@/features/challenges/queries'
import { ProfileHeader } from '@/features/player/components/ProfileHeader'
import { usePlayerSearch } from '@/features/players/hooks/usePlayerSearch'
import type { TradeTableState } from '@/features/trades/components/TradeRow'
import { useTrades } from '@/features/trades/queries'
import { tradePartners } from '@/features/trades/tradable'

/**
 * Un giocatore con le due cose che si fanno insieme: sfidarlo e proporgli uno scambio (il tavolo
 * si apre con lui già scelto).
 */
function PlayerRow({ player, note }: { player: PlayerRef; note?: string }) {
  const table: TradeTableState = { draft: { counterpart: player, give: [], receive: [] } }
  return (
    <li className="flex flex-wrap items-center gap-x-4 gap-y-2 border-t border-line-soft py-3 first:border-t-0">
      <PlayerAvatar player={player} size={44} />
      <span className="flex min-w-[8rem] flex-1 flex-col">
        <span className="truncate text-text type-body-strong">{player.nickname}</span>
        {note && <span className="text-text-muted type-meta">{note}</span>}
      </span>
      <span className="flex gap-2 max-sm:w-full max-sm:pl-15">
        <TertiaryLink
          to={newTradePath(player.id)}
          state={table}
          icon="scambi"
          aria-label={`Proponi uno scambio a ${player.nickname}`}
        >
          Scambia
        </TertiaryLink>
        <TertiaryLink
          to={newChallengePath(player.id)}
          icon="sfide"
          aria-label={`Sfida ${player.nickname}`}
        >
          Sfida
        </TertiaryLink>
      </span>
    </li>
  )
}

/**
 * Amici: le persone con cui giochi. A sinistra chi hai già sfidato o con cui hai scambiato, con
 * "Scambia" e "Sfida"; a destra "Trova un giocatore", che cerca per nome. La lista amici vera
 * (richieste, accettazione, chi è online) aspetta il suo endpoint: la pagina lo dice in una riga,
 * senza inventare amici. Le liste scorrono nei loro pannelli, la pagina no.
 */
export function FriendsPage() {
  const toPlay = useChallenges('TO_PLAY')
  const sent = useChallenges('SENT')
  const received = useTrades('RECEIVED')
  const sentTrades = useTrades('SENT')
  const closed = useTrades('CLOSED')
  const partners = tradePartners([...received, ...sentTrades, ...closed], [...toPlay, ...sent], 50)
  const [query, setQuery] = useState('')
  const search = usePlayerSearch(query)

  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-(--shell-top) pb-(--shell-bottom) xl:h-dvh xl:px-8">
      <title>Amici · Zodiax Arena</title>
      <PorticoBackdrop />
      <ProfileHeader />

      <div className="mt-6 grid min-h-0 flex-1 gap-8 pb-4 xl:grid-cols-[minmax(0,1fr)_27rem] xl:pb-8">
        <div className="flex min-h-0 flex-col xl:h-full">
          <ScrollPanel
            title="Giocatori recenti"
            className="xl:flex-1"
            header={
              <p className="mt-3 flex items-start gap-2 text-text-muted type-meta">
                <Icon name="info" size={14} className="mt-0.5 shrink-0" />
                La lista amici, con richieste e inviti, arriva con un prossimo aggiornamento.
                Intanto qui trovi chi hai sfidato o con cui hai scambiato.
              </p>
            }
          >
            {partners.length === 0 ? (
              <li className="py-4 text-text-soft type-body">
                Ancora nessuno: cerca un giocatore per nome e sfidalo, oppure proponigli uno
                scambio.
              </li>
            ) : (
              partners.map(({ player, note }) => (
                <PlayerRow key={player.id} player={player} note={note} />
              ))
            )}
          </ScrollPanel>
        </div>

        <div className="flex min-h-0 flex-col xl:h-full">
          <ScrollPanel
            title="Trova un giocatore"
            className="xl:flex-1"
            header={
              <>
                <SearchField
                  label="Cerca un giocatore per nome"
                  placeholder="Cerca un giocatore per nome"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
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
              </>
            }
          >
            {search.active && !search.failed ? (
              search.results.length > 0 ? (
                search.results.map(({ player }) => <PlayerRow key={player.id} player={player} />)
              ) : (
                !search.searching && (
                  <li className="py-3 text-text-muted type-meta">
                    Nessun giocatore con questo nome.
                  </li>
                )
              )
            ) : (
              <li className="py-3 text-text-muted type-meta">
                Scrivi il nome di chi vuoi sfidare o con cui vuoi scambiare.
              </li>
            )}
          </ScrollPanel>
        </div>
      </div>
    </main>
  )
}
