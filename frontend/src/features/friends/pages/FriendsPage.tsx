import { useState, type ReactNode } from 'react'
import { newChallengePath, newTradePath } from '@/app/paths'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { FormAlert } from '@/components/ui/FormAlert'
import { Icon } from '@/components/ui/Icon'
import { SearchField } from '@/components/ui/SearchField'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { TertiaryButton, TertiaryLink } from '@/components/ui/TertiaryButton'
import type { PlayerRef } from '@/domain/game'
import { SIGN_LABELS } from '@/domain/labels'
import { useChallenges } from '@/features/challenges/queries'
import {
  useFriendAction,
  type FriendAction,
  type FriendActionFailure,
} from '@/features/friends/hooks/useFriendAction'
import { FRIENDS_COPY as COPY, friendsSinceLabel } from '@/features/friends/messages'
import { useFriendRequests, useFriends } from '@/features/friends/queries'
import type { Friend, FriendRequest } from '@/features/friends/types'
import { ProfileHeader } from '@/features/player/components/ProfileHeader'
import { usePlayerSearch } from '@/features/players/hooks/usePlayerSearch'
import type { TradeTableState } from '@/features/trades/components/TradeRow'
import { useTrades } from '@/features/trades/queries'
import { tradePartners } from '@/features/trades/tradable'
import { daysAgoLabel } from '@/lib/dates'
import { PlayerName } from '@/features/player/components/PlayerName'

/** Dove si vede l'esito negativo di un'azione: nel pannello in cui è partita. */
const PANEL_OF: Record<FriendAction, 'friends' | 'requests' | 'search'> = {
  remove: 'friends',
  accept: 'requests',
  decline: 'requests',
  withdraw: 'requests',
  add: 'search',
}

/** La riga di un giocatore: medaglione, nome, una nota e le azioni. */
function PlayerRow({
  player,
  note,
  stacked = false,
  trailing,
  children,
}: {
  player: PlayerRef
  note?: string
  /** Azioni sempre sotto il nome (due pulsanti in una colonna stretta). */
  stacked?: boolean
  /** Azione secondaria in fondo; su telefono sale sulla riga del nome (Rimuovi). */
  trailing?: ReactNode
  children: ReactNode
}) {
  return (
    <li className="flex flex-wrap items-center gap-x-4 gap-y-2 border-t border-line-soft py-3 first:border-t-0">
      <PlayerAvatar player={player} size={44} />
      <span className="flex min-w-32 flex-1 flex-col">
        <PlayerName nickname={player.nickname} />
        {note && <span className="text-text-muted type-meta">{note}</span>}
      </span>
      <span
        className={`flex flex-wrap gap-2 ${stacked ? 'w-full pl-15' : 'max-sm:order-2 max-sm:w-full max-sm:pl-15 max-[22.5rem]:pl-0'}`}
      >
        {children}
      </span>
      {trailing && <span className="flex max-sm:order-1">{trailing}</span>}
    </li>
  )
}

/** Un'etichetta di stato al posto del pulsante (già amico, richiesta inviata). */
function StateTag({ icon, children }: { icon: 'conferma' | 'scadenza'; children: ReactNode }) {
  return (
    <span className="flex h-9 items-center gap-1.5 px-2 text-text-muted type-meta-strong">
      <Icon name={icon} size={16} />
      {children}
    </span>
  )
}

/** Il titoletto di un gruppo dentro una lista ("Ricevute", "Giocatori recenti"). */
function ListEyebrow({ children }: { children: ReactNode }) {
  return (
    <li className="pt-3 pb-1 type-eyebrow tracking-[0.1em] text-gold uppercase first:pt-1">
      {children}
    </li>
  )
}

/** L'esito negativo di un'azione, in cima al suo pannello. */
function Failure({ failure }: { failure: FriendActionFailure }) {
  return (
    <div className="mt-3">
      <FormAlert>{failure === 'changed' ? COPY.changed : COPY.failed}</FormAlert>
    </div>
  )
}

/**
 * Amici (Profilo › Amici): le persone con cui scambi e che sfidi più spesso. A sinistra gli amici,
 * con Scambia, Sfida e Rimuovi (con conferma); a destra le richieste in attesa (ricevute:
 * Accetta/Rifiuta; inviate: Ritira) e "Trova un giocatore", che cerca per nome e, finché non scrivi,
 * propone chi hai già sfidato o con cui hai scambiato. Ogni giocatore mostra il suo stato rispetto a
 * te: amico, richiesta inviata, ti ha chiesto l'amicizia, oppure Aggiungi. Gli scambi si fanno
 * solo tra amici; le sfide con tutti. La pagina è ferma, scorrono le liste.
 */
export function FriendsPage() {
  const toast = useToast()
  const friends = useFriends()
  const received = useFriendRequests('RECEIVED')
  const sent = useFriendRequests('SENT')
  const recent = tradePartners(
    [...useTrades('RECEIVED'), ...useTrades('SENT'), ...useTrades('CLOSED')],
    [...useChallenges('TO_PLAY'), ...useChallenges('SENT')],
    50,
  )
  const [query, setQuery] = useState('')
  const search = usePlayerSearch(query)
  const action = useFriendAction()
  const [removing, setRemoving] = useState<Friend | null>(null)

  const friendIds = new Set(friends.map((f) => f.player.id))
  const sentTo = new Map(sent.map((r) => [r.other.id, r]))
  const receivedFrom = new Map(received.map((r) => [r.other.id, r]))
  const failedIn = action.failed ? PANEL_OF[action.failed.action] : null
  const busy = (kind: FriendAction, target: number) =>
    action.pending?.action === kind && action.pending.target === target

  /** Esegue un'azione e, se riesce, lo dice con un avviso. */
  const run = (kind: FriendAction, target: number, done: () => void) => {
    action.run({ action: kind, target }).then(done, () => {})
  }

  const accept = (request: FriendRequest) =>
    run('accept', request.id, () =>
      toast({
        title: COPY.toast.accepted(request.other.nickname),
        text: COPY.toast.acceptedText,
        icon: 'gruppo',
      }),
    )
  const add = (player: PlayerRef) =>
    run('add', player.id, () =>
      toast({ title: COPY.toast.sent(player.nickname), icon: 'gruppo', tone: 'info' }),
    )

  /** Le azioni di un giocatore trovato, secondo il suo stato rispetto a te. */
  const relation = (player: PlayerRef) => {
    if (friendIds.has(player.id)) return <StateTag icon="conferma">{COPY.isFriend}</StateTag>
    if (sentTo.has(player.id)) return <StateTag icon="scadenza">{COPY.requestSent}</StateTag>
    const request = receivedFrom.get(player.id)
    if (request)
      return (
        <TertiaryButton
          icon="conferma"
          disabled={busy('accept', request.id)}
          onClick={() => accept(request)}
          aria-label={`Accetta l'amicizia di ${player.nickname}`}
        >
          {COPY.accept}
        </TertiaryButton>
      )
    return (
      <TertiaryButton
        icon="aggiungi"
        disabled={busy('add', player.id)}
        onClick={() => add(player)}
        aria-label={`Chiedi l'amicizia a ${player.nickname}`}
      >
        {COPY.add}
      </TertiaryButton>
    )
  }

  const hasRequests = received.length + sent.length > 0
  const suggestions = recent.filter(({ player }) => !friendIds.has(player.id))

  return (
    <main className="mx-auto flex w-full max-w-360 flex-col px-4 pt-(--shell-top) pb-(--shell-bottom) xl:h-dvh xl:px-8">
      <title>Amici · Zodiax Arena</title>
      <PorticoBackdrop />
      <ProfileHeader />

      <div className="mt-6 grid min-h-0 flex-1 grid-cols-[minmax(0,1fr)] gap-8 pb-4 xl:grid-cols-[minmax(0,1fr)_27rem] xl:pb-8">
        {/* Gli amici */}
        <div className="flex min-h-0 flex-col xl:h-full">
          <ScrollPanel
            title={COPY.title}
            aside={
              friends.length > 0 && (
                <span className="shrink-0 text-text-muted type-meta">
                  {COPY.friendsCount(friends.length)}
                </span>
              )
            }
            header={
              failedIn === 'friends' && action.failure && <Failure failure={action.failure} />
            }
          >
            {friends.length === 0 ? (
              <li className="flex flex-col gap-1 py-4">
                <span className="text-text type-body-strong">{COPY.noFriends}</span>
                <span className="text-text-soft type-body">{COPY.noFriendsHint}</span>
              </li>
            ) : (
              friends.map((friend) => {
                const { player } = friend
                const table: TradeTableState = {
                  draft: { counterpart: player, give: [], receive: [] },
                }
                const sign = friend.sign ? `${SIGN_LABELS[friend.sign]} · ` : ''
                return (
                  <PlayerRow
                    key={player.id}
                    player={player}
                    note={`${sign}${friendsSinceLabel(friend.since)}`}
                    trailing={
                      <TertiaryButton
                        tone="risk"
                        icon="elimina"
                        onClick={() => {
                          action.reset()
                          setRemoving(friend)
                        }}
                        aria-label={`Rimuovi ${player.nickname} dagli amici`}
                      >
                        {/* Su telefono solo l'icona, accanto al nome */}
                        <span className="max-sm:sr-only">{COPY.remove}</span>
                      </TertiaryButton>
                    }
                  >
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
                  </PlayerRow>
                )
              })
            )}
          </ScrollPanel>
        </div>

        {/* Richieste e ricerca. Su mobile le richieste in attesa vengono per prime */}
        <div className="flex min-h-0 flex-col gap-6 max-xl:contents xl:h-full">
          <ScrollPanel
            title={COPY.requests}
            className={hasRequests ? 'max-xl:order-first' : ''}
            header={
              failedIn === 'requests' && action.failure && <Failure failure={action.failure} />
            }
          >
            {!hasRequests && <li className="py-3 text-text-muted type-meta">{COPY.noRequests}</li>}
            {received.length > 0 && <ListEyebrow>{COPY.received}</ListEyebrow>}
            {received.map((request) => (
              <PlayerRow
                key={request.id}
                player={request.other}
                note={daysAgoLabel(request.createdAt)}
                stacked
              >
                <TertiaryButton
                  icon="conferma"
                  disabled={busy('accept', request.id)}
                  onClick={() => accept(request)}
                  aria-label={`Accetta l'amicizia di ${request.other.nickname}`}
                >
                  {COPY.accept}
                </TertiaryButton>
                <TertiaryButton
                  tone="risk"
                  icon="chiudi"
                  disabled={busy('decline', request.id)}
                  onClick={() =>
                    run('decline', request.id, () =>
                      toast({
                        title: COPY.toast.declined(request.other.nickname),
                        tone: 'info',
                      }),
                    )
                  }
                  aria-label={`Rifiuta l'amicizia di ${request.other.nickname}`}
                >
                  {COPY.decline}
                </TertiaryButton>
              </PlayerRow>
            ))}
            {sent.length > 0 && <ListEyebrow>{COPY.sent}</ListEyebrow>}
            {sent.map((request) => (
              <PlayerRow
                key={request.id}
                player={request.other}
                note={daysAgoLabel(request.createdAt)}
              >
                <TertiaryButton
                  tone="risk"
                  icon="chiudi"
                  disabled={busy('withdraw', request.id)}
                  onClick={() =>
                    run('withdraw', request.id, () =>
                      toast({
                        title: COPY.toast.withdrawn(request.other.nickname),
                        tone: 'info',
                      }),
                    )
                  }
                  aria-label={`Ritira la richiesta a ${request.other.nickname}`}
                >
                  {COPY.withdraw}
                </TertiaryButton>
              </PlayerRow>
            ))}
          </ScrollPanel>

          <ScrollPanel
            title={COPY.search}
            className="xl:flex-1"
            header={
              <>
                <SearchField
                  label={COPY.searchLabel}
                  placeholder={COPY.searchLabel}
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  className="mt-4"
                />
                {query.trim() && !search.active && (
                  <p className="mt-2 text-text-muted type-meta">{COPY.searchMin}</p>
                )}
                {search.active && search.failed && (
                  <div className="mt-2">
                    <FormAlert>{COPY.searchFailed}</FormAlert>
                  </div>
                )}
                {failedIn === 'search' && action.failure && <Failure failure={action.failure} />}
              </>
            }
          >
            {search.active && !search.failed ? (
              search.results.length > 0 ? (
                search.results.map(({ player }) => (
                  <PlayerRow key={player.id} player={player}>
                    {relation(player)}
                  </PlayerRow>
                ))
              ) : (
                !search.searching && (
                  <li className="py-3 text-text-muted type-meta">{COPY.noResults}</li>
                )
              )
            ) : suggestions.length > 0 ? (
              <>
                <ListEyebrow>{COPY.recent}</ListEyebrow>
                {suggestions.map(({ player, note }) => (
                  <PlayerRow key={player.id} player={player} note={note}>
                    {relation(player)}
                  </PlayerRow>
                ))}
              </>
            ) : (
              <li className="py-3 text-text-muted type-meta">{COPY.searchHint}</li>
            )}
          </ScrollPanel>
        </div>
      </div>

      {removing && (
        <Dialog
          sheet
          label={COPY.removeTitle(removing.player.nickname)}
          onClose={() => setRemoving(null)}
          className="max-w-[30rem]"
        >
          <div className="flex flex-col gap-4 px-6 pt-8 pb-6 md:px-8">
            <h2 className="pr-12 type-h2-m text-text md:type-h2">
              {COPY.removeTitle(removing.player.nickname)}
            </h2>
            <p className="text-text-soft type-body">{COPY.removeText}</p>
            <div className="flex flex-wrap items-center justify-end gap-3 max-sm:flex-nowrap max-sm:[&>*]:min-w-0 max-sm:[&>*]:flex-1">
              <SecondaryButton onClick={() => setRemoving(null)} className="w-36">
                {COPY.cancel}
              </SecondaryButton>
              <TertiaryButton
                tone="risk"
                icon="elimina"
                disabled={busy('remove', removing.player.id)}
                onClick={() => {
                  const name = removing.player.nickname
                  setRemoving(null)
                  run('remove', removing.player.id, () =>
                    toast({ title: COPY.toast.removed(name), tone: 'info' }),
                  )
                }}
              >
                {COPY.remove}
              </TertiaryButton>
            </div>
          </div>
        </Dialog>
      )}
    </main>
  )
}
