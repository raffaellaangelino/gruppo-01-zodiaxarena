import { useSuspenseQuery } from '@tanstack/react-query'
import { Link, Navigate, useParams } from 'react-router'
import { PATHS, newChallengePath, newTradePath } from '@/app/paths'
import { ElementEmblem } from '@/components/game/ElementEmblem'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { GoldLink } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { Medallion } from '@/components/ui/Medallion'
import { SecondaryLink } from '@/components/ui/SecondaryButton'
import { GOD_LABELS, GOD_REALMS, SIGN_GLYPHS, SIGN_LABELS } from '@/domain/labels'
import { useCatalog } from '@/features/cards/queries'
import { useChallenges } from '@/features/challenges/queries'
import { useFriends } from '@/features/friends/queries'
import { FactionPanel } from '@/features/player/components/FactionPanel'
import { ProfileStats } from '@/features/player/components/ProfileStats'
import { Showcase } from '@/features/player/components/Showcase'
import { PROFILE_COPY as COPY } from '@/features/player/messages'
import type { PublicProfile } from '@/features/player/profile'
import { publicProfileQuery } from '@/features/player/queries'

/**
 * Profilo pubblico (S17, tavola Profilo-Pubblico, `/giocatore/:nickname`): chi è (Fazione solo
 * se avete già giocato insieme, D-014), le statistiche, come è andata tra voi, la sua vetrina e
 * la sua Fazione. In alto Sfida e, se siete amici, Proponi uno scambio (gli scambi sono solo
 * tra amici). Se c'è già una sfida in attesa tra voi, Sfida porta a quella. Il proprio nickname
 * porta al proprio profilo; un nickname che non esiste lo dice.
 *
 * Non ci sono "Invita nel trio" (i gruppi sono rimandati, D-024) né l'ultimo scambio (il backend
 * non lo manda).
 */
export function PublicProfilePage() {
  const { nickname = '' } = useParams()
  const profile = useSuspenseQuery(publicProfileQuery(nickname)).data
  if (profile?.isMe) return <Navigate to={PATHS.profile} replace />
  return (
    <main className="mx-auto w-full max-w-[90rem] px-4 pt-(--shell-top) pb-[calc(var(--shell-bottom)+2rem)] xl:px-8 [@media(max-height:50rem)]:pb-(--shell-bottom)">
      <title>{`${profile?.nickname ?? nickname} · Zodiax Arena`}</title>
      <PorticoBackdrop />
      {profile ? <Profile profile={profile} /> : <NotFound />}
    </main>
  )
}

/** Il profilo di un giocatore trovato. */
function Profile({ profile }: { profile: PublicProfile }) {
  const { byId } = useCatalog()
  const friends = useFriends()
  const toPlay = useChallenges('TO_PLAY')
  const isFriend = friends.some((f) => f.player.id === profile.id)
  const { faction } = profile
  const realm = faction ? GOD_REALMS[faction.god] : null
  const cards = profile.showcase.flatMap((id) => byId.get(id) ?? [])
  // Una sfida in attesa tra voi: se l'ha lanciata lui è tra quelle da giocare, se no tra le inviate
  const pending = profile.pendingChallengeId
  const pendingPath = toPlay.some((c) => c.id === pending) ? PATHS.challenges : PATHS.challengesSent
  const h2h = profile.headToHead
  const versus = h2h && COPY.headToHead(profile.nickname, h2h)
  const played = h2h ? h2h.wins + h2h.losses + h2h.draws : 0

  return (
    <>
      {/* La testata occupa tutta la larghezza: i pulsanti stanno in alto a destra (tavola) */}
      <header className="mt-4 flex flex-wrap items-center gap-x-8 gap-y-5 xl:mt-8">
        <div className="flex min-w-0 flex-1 items-center gap-5">
          <Medallion size={92} variant="large">
            {faction ? (
              <ElementEmblem element={faction.element} size={76} />
            ) : (
              <span className="font-display text-[2rem] font-bold text-gold-bright">
                {profile.nickname.charAt(0).toUpperCase()}
              </span>
            )}
          </Medallion>
          <div className="flex min-w-0 flex-col gap-1.5">
            <p className="type-eyebrow tracking-[0.12em] text-gold uppercase">
              {COPY.publicEyebrow}
            </p>
            <h1 className="truncate text-text type-h1-m xl:type-h1">{profile.nickname}</h1>
            <p className="flex flex-wrap items-center gap-x-5 gap-y-1 text-text-soft type-meta">
              {faction && realm && (
                <span className="flex items-center gap-1.5">
                  <Icon name="fazione" size={14} className="text-gold" />
                  <b className="text-text">{GOD_LABELS[faction.god].name}</b> · {realm.realm}
                </span>
              )}
              <span className="flex items-center gap-1.5">
                <span aria-hidden="true" className="font-symbol text-gold">
                  {SIGN_GLYPHS[profile.sign]}
                </span>
                Segno: {SIGN_LABELS[profile.sign]}
              </span>
              {profile.joinedAt && <span>{COPY.joined(profile.joinedAt)}</span>}
            </p>
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-3 max-sm:w-full">
          {isFriend && (
            <SecondaryLink to={newTradePath(profile.id)} className="w-60 max-sm:w-full">
              {COPY.proposeTrade}
            </SecondaryLink>
          )}
          {pending !== null ? (
            <GoldLink to={pendingPath} className="w-48 max-sm:w-full">
              {COPY.pendingChallenge}
            </GoldLink>
          ) : (
            <GoldLink to={newChallengePath(profile.id)} className="w-48 max-sm:w-full">
              {COPY.challenge}
            </GoldLink>
          )}
        </div>
      </header>

      <div className="mt-6 grid grid-cols-[minmax(0,1fr)] items-start gap-8 xl:grid-cols-[minmax(0,1fr)_27rem]">
        <div className="flex min-w-0 flex-col gap-6">
          <ProfileStats stats={profile.stats} className="border-y border-line-soft py-5" />

          <p className="flex items-center gap-3 text-text type-body">
            <Icon name="sfide" size={20} className="shrink-0 text-gold" />
            {versus && played > 0 ? (
              <span>
                {versus.lead} <b>{versus.score}</b>
              </span>
            ) : (
              <span className="text-text-soft">{COPY.neverPlayed(profile.nickname)}</span>
            )}
          </p>

          <Showcase cards={cards} emptyText={COPY.emptyPublic(profile.nickname)} />
        </div>

        {faction && (
          <div className="flex flex-col gap-5">
            <FactionPanel faction={faction} />
          </div>
        )}
      </div>
    </>
  )
}

/** Nessun giocatore con questo nickname. */
function NotFound() {
  return (
    <section className="mt-16 flex flex-col items-center gap-4 text-center">
      <span
        aria-hidden="true"
        className="flex size-30 items-center justify-center rounded-full border border-dashed border-gold-bright/35 bg-bg-deep/50 text-gold-bright/50"
      >
        <Icon name="profilo" size={48} />
      </span>
      <h1 className="type-h2 tracking-[0.08em] text-text uppercase">{COPY.notFound.title}</h1>
      <p className="max-w-[28.75rem] text-text-muted type-body">{COPY.notFound.text}</p>
      <Link
        to={PATHS.friends}
        className="hit-area relative text-gold-bright no-underline type-meta-strong hover:underline"
      >
        {COPY.notFound.back} ›
      </Link>
    </section>
  )
}
