import { Outlet } from 'react-router'
import { PATHS, newChallengePath } from '@/app/paths'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { PageTabs } from '@/components/navigation/PageTabs'
import { GoldLink } from '@/components/ui/GoldButton'
import { CHALLENGES_COPY } from '@/features/challenges/messages'
import { useChallenges } from '@/features/challenges/queries'
import { usePlayerSummary } from '@/features/player/queries'
import { PageHeader } from '@/components/layout/PageHeader'

/**
 * Cornice della sezione Sfide (tavole Sfide, Sfide-Inviate e Sfide-Storico): titolo, schede
 * "Da giocare", "Inviate" e "Storico", "Nuova sfida" a destra; sotto, la scheda aperta.
 */
export function ChallengesLayout() {
  const toPlay = useChallenges('TO_PLAY')
  const pending = toPlay.filter((c) => c.status === 'PENDING').length
  // Rotoli non ancora visti (da sfidante o da sfidato): si guardano nello Storico
  const replays = usePlayerSummary().pending.replays

  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-(--shell-top) pb-(--shell-bottom) xl:h-dvh xl:px-8">
      <title>Sfide · Zodiax Arena</title>
      <PorticoBackdrop />
      <PageHeader
        title={CHALLENGES_COPY.title}
        tabs={
          <PageTabs
            label="Sezioni delle sfide"
            tabs={[
              { to: PATHS.challenges, label: CHALLENGES_COPY.tabs.toPlay, count: pending },
              { to: PATHS.challengesSent, label: CHALLENGES_COPY.tabs.sent },
              {
                to: PATHS.challengesHistory,
                label: CHALLENGES_COPY.tabs.history,
                count: replays,
                countLabel: CHALLENGES_COPY.replaysToWatch,
              },
            ]}
          />
        }
        aside={
          <GoldLink to={newChallengePath()} className="w-50 max-sm:w-full">
            {CHALLENGES_COPY.newChallenge}
          </GoldLink>
        }
      />
      {/* La sezione sta in uno schermo: le liste lunghe scorrono dentro i loro pannelli */}
      <div className="mt-6 flex min-h-0 min-w-0 flex-1 flex-col pb-4 xl:pb-8">
        <Outlet />
      </div>
    </main>
  )
}
