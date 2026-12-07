import { Link } from 'react-router'
import { PATHS } from '@/app/paths'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { Icon } from '@/components/ui/Icon'
import { ChallengesEmptyState } from '@/features/challenges/components/ChallengesEmptyState'
import { GoneNotice } from '@/features/challenges/components/GoneNotice'
import { RematchPanel } from '@/features/challenges/components/RematchPanel'
import { PlayWithBar, ReceivedChallengeRow } from '@/features/challenges/components/ToPlayRows'
import { useChallengeAction } from '@/features/challenges/hooks/useChallengeAction'
import { CHALLENGES_COPY } from '@/features/challenges/messages'
import { recentOpponents } from '@/features/challenges/opponents'
import { useChallenges } from '@/features/challenges/queries'
import type { Challenge } from '@/features/challenges/types'
import { useMyDeck } from '@/features/decks/queries'

/**
 * Sotto i 1280 px la colonna non ha un'altezza (sotto c'è "Sfida di nuovo" e la pagina scorre):
 * il pannello si ferma a circa cinque righe e la lista scorre dentro.
 */
const MOBILE_CAP = 'max-xl:max-h-[min(28rem,70dvh)]'

/** Sfida giocata con la sua partita: si può aprire il Rotolo. */
const hasMatch = (c: Challenge): c is Challenge & { matchId: number } => c.matchId !== null

/**
 * Sfide · Da giocare (S09, tavole Sfide, Sfide-Vuota, Sfide-Stati): le sfide ricevute da accettare
 * o rifiutare, in un pannello; a destra "Sfida di nuovo". Se non ce ne sono, lo stato vuoto con
 * "Nuova sfida".
 *
 * La pagina non scorre: come in Inviate e Storico, il pannello è alto quanto le sue righe finché
 * c'è spazio, poi si ferma e scorre solo la lista, con titolo e intestazione fermi. Con quale
 * Cielo rispondi vale per tutte le sfide: sta una volta sola, in cima.
 *
 * I Rotoli da guardare non hanno qui un pannello (decisione dell'utente, 06/12): stanno nello
 * Storico, in cima come "Da vedere". Qui resta una riga che porta
 * allo Storico, così le sfide ricevute non vengono schiacciate.
 */
export function ChallengesToPlayPage() {
  const toPlay = useChallenges('TO_PLAY')
  const sent = useChallenges('SENT')
  const decline = useChallengeAction('decline')
  const { deck } = useMyDeck()

  const received = toPlay.filter((c) => c.status === 'PENDING')
  const replays = toPlay.filter((c) => c.status === 'PLAYED').filter(hasMatch)
  const gone = decline.failure === 'gone' || decline.failure === 'expired' ? decline.failed : null

  // I Rotoli da guardare stanno nello Storico (in cima, "Da vedere"): qui solo una
  // riga che ci porta, così le sfide ricevute hanno tutto lo spazio
  const replaysLink = replays.length > 0 && (
    <p className="flex shrink-0 items-center gap-2 text-text-soft type-meta">
      <Icon name="rotolo" size={16} className="text-gold" />
      <span>{CHALLENGES_COPY.replaysWaiting(replays.length)}</span>
      <Link
        to={PATHS.challengesHistory}
        className="hit-area relative text-gold-bright no-underline type-meta-strong hover:underline"
      >
        {CHALLENGES_COPY.inHistory} ›
      </Link>
    </p>
  )

  if (received.length === 0 && !gone) {
    return (
      <div className="flex flex-col items-center">
        <ChallengesEmptyState {...CHALLENGES_COPY.emptyToPlay} withAction />
        {replaysLink}
      </div>
    )
  }

  return (
    // Da 1280 px la sezione sta in uno schermo; sotto, la pagina scorre (c'è anche "Sfida di nuovo")
    <div className="grid items-start gap-8 xl:min-h-0 xl:flex-1 xl:grid-cols-[minmax(0,1fr)_27rem]">
      {/* Le sfide ricevute hanno tutta la colonna: il pannello si ferma al fondo e scorre dentro */}
      <div className="flex min-h-0 flex-col gap-4 xl:h-full">
        {gone && <GoneNotice challenge={gone} expired={decline.failure === 'expired'} />}
        {received.length > 0 && (
          <ScrollPanel
            title={CHALLENGES_COPY.receivedSection}
            header={<PlayWithBar deck={deck} />}
            className={MOBILE_CAP}
          >
            {received.map((challenge) => (
              <ReceivedChallengeRow
                key={challenge.id}
                challenge={challenge}
                deck={deck}
                onDecline={() => decline.run(challenge)}
                declining={decline.pendingId === challenge.id}
                error={
                  decline.failure === 'failed' && decline.failed?.id === challenge.id
                    ? CHALLENGES_COPY.actionFailed
                    : undefined
                }
              />
            ))}
          </ScrollPanel>
        )}
        {replaysLink}
      </div>
      <RematchPanel opponents={recentOpponents([...toPlay, ...sent])} />
    </div>
  )
}
