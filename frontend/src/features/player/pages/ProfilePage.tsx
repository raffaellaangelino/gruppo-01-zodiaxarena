import { useState } from 'react'
import { useSuspenseQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { PATHS } from '@/app/paths'
import { CardFan } from '@/components/game/CardFan'
import { ElementEmblem } from '@/components/game/ElementEmblem'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { TilePanel } from '@/components/panels/TilePanel'
import { Icon } from '@/components/ui/Icon'
import { LineTitle } from '@/components/ui/LineTitle'
import { Medallion } from '@/components/ui/Medallion'
import type { Tier } from '@/domain/game'
import { GOD_REALMS, GOD_LABELS, SIGN_GLYPHS, SIGN_LABELS } from '@/domain/labels'
import { GOD_ELEMENT } from '@/domain/rules'
import { useChallenges } from '@/features/challenges/queries'
import { CollectionProgress } from '@/features/collection/components/CollectionProgress'
import { useCollectionEntries } from '@/features/collection/queries'
import { cardThumb } from '@/features/cards/thumb'
import { useMyDeck } from '@/features/decks/queries'
import { FRIENDS_COPY, friendsSinceLabel } from '@/features/friends/messages'
import { useFriendRequests, useFriends } from '@/features/friends/queries'
import { useCatalog } from '@/features/cards/queries'
import { FactionPanel } from '@/features/player/components/FactionPanel'
import { ProfileHeader } from '@/features/player/components/ProfileHeader'
import { ProfileStats } from '@/features/player/components/ProfileStats'
import { Showcase } from '@/features/player/components/Showcase'
import { ShowcaseDialog } from '@/features/player/components/ShowcaseDialog'
import { PROFILE_COPY } from '@/features/player/messages'
import { SHOWCASE_MAX } from '@/features/player/profile'
import { myProfileQuery, usePlayerSummary } from '@/features/player/queries'
import { useTrades } from '@/features/trades/queries'
import { PlayerName } from '@/features/player/components/PlayerName'

/** Rarità dalla più preziosa, per la vetrina. */
const TIER_RANK: Record<Tier, number> = { ASCENDANT: 0, LEGENDARY: 1, EPIC: 2, RARE: 3, COMMON: 4 }

/** Riga di un pannello: testo e collegamento a destra. */
function PanelLink({ to, children }: { to: string; children: string }) {
  return (
    <Link
      to={to}
      className="hit-area relative ml-auto shrink-0 text-gold-bright no-underline type-meta-strong hover:underline"
    >
      {children} ›
    </Link>
  )
}

/**
 * Il tuo profilo (tavola Profilo): chi sei (Fazione e regno, segno, da quando), le statistiche
 * delle partite, il tuo Cielo, l'avanzamento della Collezione e la vetrina che scegli tu (fino a
 * 6 carte; finché non scegli, le più rare); a destra la Fazione, cosa ti aspetta oggi e gli
 * amici. Statistiche, data e vetrina da `GET /api/players/me/profile` (contratto §10.3).
 */
export function ProfilePage() {
  const player = usePlayerSummary()
  const { entries, collection } = useCollectionEntries()
  const { deck } = useMyDeck()
  const toPlay = useChallenges('TO_PLAY')
  const received = useTrades('RECEIVED')
  const friends = useFriends()
  const requests = useFriendRequests('RECEIVED').length

  const profile = useSuspenseQuery(myProfileQuery).data
  const { byId } = useCatalog()
  const [editing, setEditing] = useState(false)
  // Le tue carte, le più rare prima: fra queste si sceglie la vetrina
  const owned = entries
    .filter((e) => e.owned)
    .sort((a, b) => TIER_RANK[a.card.tier] - TIER_RANK[b.card.tier] || a.order - b.order)
    .map((e) => e.card)
  const chosen = profile.showcase
  // Finché non la scegli, la vetrina mostra le tue 6 carte più rare
  const showcase =
    chosen.length > 0 ? chosen.flatMap((id) => byId.get(id) ?? []) : owned.slice(0, SHOWCASE_MAX)
  const faction = player.faction
  const realm = faction ? GOD_REALMS[faction.god] : null
  const benefiting = faction
    ? (deck?.cards.filter((c) => c.type === 'CREATURE' && c.element === GOD_ELEMENT[faction.god])
        .length ?? 0)
    : 0
  const challengesWaiting = toPlay.filter((c) => c.status === 'PENDING').length
  const replays = toPlay.filter((c) => c.status === 'PLAYED').length
  const tradesWaiting = received.filter((t) => t.status === 'PENDING').length

  return (
    <main className="mx-auto w-full max-w-[90rem] px-4 pt-(--shell-top) pb-[calc(var(--shell-bottom)+2rem)] xl:px-8 [@media(max-height:50rem)]:pb-(--shell-bottom)">
      <title>Profilo · Zodiax Arena</title>
      <PorticoBackdrop />
      <ProfileHeader />

      <div className="mt-6 grid grid-cols-[minmax(0,1fr)] items-start gap-8 xl:grid-cols-[minmax(0,1fr)_27rem]">
        <div className="flex min-w-0 flex-col gap-6">
          {/* Chi sei */}
          <div className="flex items-center gap-5">
            <Medallion size={92} variant="large">
              {faction ? (
                <ElementEmblem element={faction.element} size={76} />
              ) : (
                <Icon name="profilo" size={32} className="text-gold-bright" />
              )}
            </Medallion>
            <div className="flex min-w-0 flex-col gap-2">
              <h2 className="truncate text-text type-h1-m xl:type-h1">{player.nickname}</h2>
              <p className="flex flex-wrap items-center gap-x-5 gap-y-1 text-text-soft type-meta">
                {faction && realm && (
                  <span className="flex items-center gap-1.5">
                    <Icon name="fazione" size={14} className="text-gold" />
                    <b className="text-text">{GOD_LABELS[faction.god].name}</b> · {realm.realm}
                  </span>
                )}
                <span className="flex items-center gap-1.5">
                  <span aria-hidden="true" className="font-symbol text-gold">
                    {SIGN_GLYPHS[player.sign]}
                  </span>
                  Segno: {SIGN_LABELS[player.sign]}
                </span>
                {profile.joinedAt && <span>{PROFILE_COPY.joined(profile.joinedAt)}</span>}
              </p>
            </div>
          </div>

          <ProfileStats
            stats={profile.stats}
            className="border-t border-line-soft pt-5 [@media(max-height:46rem)]:pt-3"
          />

          {/* Il tuo Cielo e la Collezione. Se il testo non ci sta (telefono), il link va sotto a destra
              invece di stringere il testo su tre righe */}
          <div className="flex flex-col gap-4 border-y border-line-soft py-5 [@media(max-height:46rem)]:gap-2 [@media(max-height:46rem)]:py-3">
            <div className="flex flex-wrap items-center gap-4">
              {deck && <CardFan cards={deck.cards.map(cardThumb)} cardWidth={34} step={14} />}
              <span className="flex min-w-40 flex-1 flex-col">
                <span className="font-display text-[1.125rem] font-bold text-text">
                  {deck?.name ?? 'Il tuo Cielo'}
                </span>
                <span className="text-text-muted type-meta">
                  il tuo Cielo ·{' '}
                  {deck ? (deck.valid ? 'pronto per le sfide' : 'da correggere') : 'da comporre'}
                </span>
              </span>
              <PanelLink to={PATHS.deck}>Apri il Cielo</PanelLink>
            </div>
            <div className="flex flex-wrap items-center gap-4">
              <div className="min-w-72 flex-1">
                <CollectionProgress progress={collection.progress} />
              </div>
              <PanelLink to={PATHS.collection}>Collezione</PanelLink>
            </div>
          </div>

          {/* Vetrina: quella scelta, oppure le più rare finché non scegli */}
          <Showcase
            cards={showcase}
            note={chosen.length === 0 && showcase.length > 0 ? PROFILE_COPY.rarest : undefined}
            onEdit={owned.length > 0 ? () => setEditing(true) : undefined}
            emptyText={PROFILE_COPY.emptyOwn}
          />
          {editing && (
            <ShowcaseDialog owned={owned} current={chosen} onClose={() => setEditing(false)} />
          )}
        </div>

        <div className="flex flex-col gap-5 [@media(max-height:46rem)]:gap-2 [@media(min-height:46.0625rem)_and_(max-height:50rem)]:gap-3">
          {faction && <FactionPanel faction={faction} benefiting={benefiting} />}

          <TilePanel aria-label="Oggi">
            <ul className="flex flex-col px-6 pt-5 pb-3 [@media(max-height:50rem)]:pt-4 [@media(max-height:50rem)]:pb-2">
              <li className="pb-1">
                <LineTitle stretch>Oggi</LineTitle>
              </li>
              {[
                {
                  n: challengesWaiting,
                  text: 'sfide da giocare',
                  to: PATHS.challenges,
                  label: 'Sfide',
                },
                { n: replays, text: 'partite da guardare', to: PATHS.challenges, label: 'Guarda' },
                {
                  n: tradesWaiting,
                  text: 'proposte di scambio',
                  to: PATHS.trades,
                  label: 'Scambi',
                },
              ].map((row) => (
                <li
                  key={row.text}
                  className="flex items-center justify-between gap-4 border-t border-line-soft py-3 first-of-type:border-t-0 [@media(max-height:50rem)]:py-2"
                >
                  <span className="text-text-soft type-meta">
                    <b className="text-text">{row.n}</b> {row.text}
                  </span>
                  {row.n > 0 && <PanelLink to={row.to}>{row.label}</PanelLink>}
                </li>
              ))}
            </ul>
          </TilePanel>

          <TilePanel aria-label="Amici">
            <div className="flex flex-col px-6 pt-5 pb-4 [@media(max-height:50rem)]:pt-4">
              <div className="flex items-center gap-4">
                <LineTitle stretch>Amici</LineTitle>
                {friends.length > 0 && (
                  <span className="shrink-0 text-text-muted type-meta">
                    {FRIENDS_COPY.friendsCount(friends.length)}
                  </span>
                )}
              </div>
              {friends.length === 0 ? (
                <p className="py-3 text-text-muted type-meta">
                  Aggiungi i tuoi amici per scambiare le carte.
                </p>
              ) : (
                <ul className="mt-1 [@media(max-height:50rem)]:[&>li:nth-child(n+3)]:hidden">
                  {friends.slice(0, 3).map(({ player: p, sign, since }) => (
                    <li
                      key={p.id}
                      className="flex items-center gap-3 border-t border-line-soft py-3 first:border-t-0"
                    >
                      <PlayerAvatar player={p} size={36} />
                      <span className="flex min-w-0 flex-1 flex-col">
                        <PlayerName nickname={p.nickname} />
                        <span className="text-text-muted type-meta">
                          {sign ? `${SIGN_LABELS[sign]} · ` : ''}
                          {friendsSinceLabel(since)}
                        </span>
                      </span>
                    </li>
                  ))}
                </ul>
              )}
              <span className="flex items-center justify-between gap-4 border-t border-line-soft pt-3">
                <span className="text-text-soft type-meta">
                  {requests > 0 && (
                    <>
                      <b className="text-text">{requests}</b>{' '}
                      {requests === 1 ? 'richiesta in attesa' : 'richieste in attesa'}
                    </>
                  )}
                </span>
                <PanelLink to={PATHS.friends}>Amici</PanelLink>
              </span>
            </div>
          </TilePanel>
        </div>
      </div>
    </main>
  )
}
