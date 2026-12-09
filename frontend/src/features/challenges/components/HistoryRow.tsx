import { MEDIA } from '@/config/breakpoints'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { matchPath } from '@/app/paths'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { Icon, type IconName } from '@/components/ui/Icon'
import { TertiaryLink } from '@/components/ui/TertiaryButton'
import { HISTORY_COPY as COPY } from '@/features/challenges/messages'
import type { MatchHistoryItem } from '@/features/matches/history'
import type { MatchOutcome } from '@/features/matches/types'
import { shortDateLabel } from '@/lib/dates'
import { PlayerName } from '@/features/player/components/PlayerName'

/** Colonne della tabella, uguali per l'intestazione e per le righe (da `md` in su). */
export const HISTORY_COLUMNS =
  'md:grid md:grid-cols-[5.5rem_minmax(10rem,1.2fr)_8.5rem_minmax(0,1.6fr)_4.5rem_7rem] md:items-center md:gap-x-4'

/** Esito: icona, colore e nome (mai solo il colore). */
const RESULT_VIEW: Record<MatchOutcome, { icon: IconName; tone: string }> = {
  WIN: { icon: 'vittoria', tone: 'text-success' },
  LOSS: { icon: 'sconfitta', tone: 'text-danger' },
  DRAW: { icon: 'pareggio', tone: 'text-text-soft' },
}

/** Come è finita, in parole (stesse frasi del Verdetto). */
function howItEnded(item: MatchHistoryItem): string {
  const rounds = item.rounds ?? 0
  switch (item.endReason) {
    case 'KO':
      return COPY.ko(rounds)
    case 'DECKS_EXHAUSTED':
      return COPY.decksExhausted(rounds)
    case 'ROUND_LIMIT':
      return COPY.roundLimit(rounds)
    default:
      return ''
  }
}

/** La data con la maiuscola: "Oggi", "Ieri", "8 nov". */
const when = (iso: string) => {
  const label = shortDateLabel(iso)
  return label.charAt(0).toUpperCase() + label.slice(1)
}

/**
 * Una partita dello Storico (tavola Sfide-Storico): quando, avversario, esito, come è finita, PV
 * finali e il Rotolo. Finché non l'hai vista l'esito resta nascosto ("Da vedere") e l'azione è
 * "Guarda". Su schermi stretti le colonne vanno a capo.
 */
export function HistoryRow({ item }: { item: MatchHistoryItem }) {
  const { opponent } = item
  const result = item.seen && item.result ? RESULT_VIEW[item.result] : null
  const isPhone = !useMediaQuery(MEDIA.tablet)
  const status =
    result && item.result ? (
      <span className={`flex items-center gap-1.5 type-meta-strong ${result.tone}`}>
        <Icon name={result.icon} size={16} />
        {COPY.result[item.result]}
      </span>
    ) : (
      <span className="flex items-center gap-1.5 text-gold-bright type-meta-strong">
        <Icon name="rotolo" size={16} />
        {COPY.unseen}
      </span>
    )
  const score = item.seen && item.finalHp && (
    <>
      <span aria-hidden="true">
        {item.finalHp.me} – {item.finalHp.opponent}
      </span>
      <span className="sr-only">{COPY.hpLabel(item.finalHp.me, item.finalHp.opponent)}</span>
    </>
  )
  const link = (size: 's' | 'm') => (
    <TertiaryLink
      size={size}
      to={matchPath(item.id)}
      icon="rotolo"
      aria-label={
        item.seen ? COPY.replayLabel(opponent.nickname) : COPY.watchLabel(opponent.nickname)
      }
    >
      {item.seen ? COPY.replay : COPY.watch}
    </TertiaryLink>
  )

  // Telefono (rev. 07/12): due righe. In alto avatar, nome ed esito con i PV a destra; sotto quando
  // e come è finita, con il Rotolo a destra.
  if (isPhone)
    return (
      <li className="relative grid grid-cols-[auto_minmax(0,1fr)_auto] items-center gap-x-3 gap-y-1 border-t border-line-soft py-3 motion-safe:animate-enter">
        <PlayerAvatar player={opponent} size={36} />
        <span className="flex min-w-0 flex-col">
          <PlayerName nickname={opponent.nickname} />
          {status}
        </span>
        <span className="text-text tabular-nums type-body-strong">{score}</span>
        <span className="col-span-3 flex items-center gap-3">
          <span className="min-w-0 flex-1 text-text-muted type-caption">
            {when(item.playedAt)} · {item.seen ? howItEnded(item) : COPY.hidden}
          </span>
          <span className="shrink-0">{link('s')}</span>
        </span>
      </li>
    )

  return (
    <li
      // relative: il testo per gli screen reader resta dentro la lista che scorre. Entra con una
      // dissolvenza (le righe che arrivano scorrendo non compaiono di colpo)
      className={`relative flex flex-wrap items-center gap-x-4 gap-y-2 border-t border-line-soft py-3 motion-safe:animate-enter ${HISTORY_COLUMNS}`}
    >
      <span className="w-14 text-text-muted type-meta md:w-auto">{when(item.playedAt)}</span>
      <span className="flex min-w-0 items-center gap-3">
        <PlayerAvatar player={opponent} size={36} />
        <PlayerName nickname={opponent.nickname} />
      </span>
      {result && item.result ? (
        <span className={`flex items-center gap-1.5 type-meta-strong ${result.tone}`}>
          <Icon name={result.icon} size={16} />
          {COPY.result[item.result]}
        </span>
      ) : (
        <span className="flex items-center gap-1.5 text-gold-bright type-meta-strong">
          <Icon name="rotolo" size={16} />
          {COPY.unseen}
        </span>
      )}
      <span className="min-w-0 flex-1 basis-40 text-text-muted type-meta md:basis-auto">
        {item.seen ? howItEnded(item) : COPY.hidden}
      </span>
      <span className="text-text tabular-nums type-body-strong md:text-right">
        {item.seen && item.finalHp && (
          <>
            <span aria-hidden="true">
              {item.finalHp.me} – {item.finalHp.opponent}
            </span>
            <span className="sr-only">{COPY.hpLabel(item.finalHp.me, item.finalHp.opponent)}</span>
          </>
        )}
      </span>
      <span className="ml-auto flex justify-end md:ml-0">
        <TertiaryLink
          to={matchPath(item.id)}
          icon="rotolo"
          aria-label={
            item.seen ? COPY.replayLabel(opponent.nickname) : COPY.watchLabel(opponent.nickname)
          }
        >
          {item.seen ? COPY.replay : COPY.watch}
        </TertiaryLink>
      </span>
    </li>
  )
}

/** Una barra del segnaposto, larga quanto il testo che sostituisce. */
const bar = 'block h-3 rounded-pill bg-text-muted/15'

/**
 * Riga segnaposto dello Storico, mentre le partite arrivano: stessa altezza e stesse colonne
 * di una riga vera, così quando arrivano i dati nulla si sposta. Respira piano come il prossimo
 * passo di una costellazione; con "riduci movimento" resta ferma. Decorativa: chi usa lo screen
 * reader sente "Carico…" dall'annuncio della lista.
 */
export function HistoryRowSkeleton() {
  return (
    <div
      aria-hidden="true"
      className={`flex flex-wrap items-center gap-x-4 gap-y-2 border-t border-line-soft py-3 motion-safe:animate-next ${HISTORY_COLUMNS}`}
    >
      <span className={`${bar} w-12`} />
      <span className="flex items-center gap-3">
        <span className="size-9 shrink-0 rounded-full border border-gold/25" />
        <span className={`${bar} w-28`} />
      </span>
      <span className={`${bar} w-20`} />
      <span className={`${bar} w-40 max-md:basis-40`} />
      <span className={`${bar} w-12 md:ml-auto`} />
      <span className="rounded-sm ml-auto h-9 w-28 border border-gold/20 md:ml-0" />
    </div>
  )
}
