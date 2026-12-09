import { Link } from 'react-router'
import { PATHS, playChallengePath, tradeProposalPath } from '@/app/paths'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { TilePanel } from '@/components/panels/TilePanel'
import { GoldLink } from '@/components/ui/GoldButton'
import { Icon, type IconName } from '@/components/ui/Icon'
import { LineTitle } from '@/components/ui/LineTitle'
import { NEXT_MOVE_COPY } from '@/features/home/messages'
import type { NextMove } from '@/features/home/nextMove'
import { daysAgoLabel, daysUntil } from '@/lib/dates'
import { plural } from '@/lib/plural'

/** Proprietà di {@link NextMovePanel}. */
export interface NextMovePanelProps {
  move: NextMove
  /** Falso se il Cielo con cui giochi non rispetta il regolamento: prima va corretto. */
  deckValid: boolean
  /** Mobile: titolo più piccolo. */
  compact: boolean
  className?: string
}

/**
 * La prossima mossa (Home, a destra della scena): una sola cosa da fare in evidenza, con la sua
 * azione, come nei giochi di carte. Le altre sono contate in fondo e portano alla loro sezione;
 * le novità restano nella campanella. Alto quanto il contenuto: non scorre mai.
 */
export function NextMovePanel({ move, deckValid, compact, className = '' }: NextMovePanelProps) {
  const { focus, moreChallenges, moreTrades } = move
  const isChallenge = focus.kind === 'CHALLENGE_RECEIVED'
  const player = focus.from

  const action = isChallenge
    ? deckValid
      ? {
          to: playChallengePath(focus.id),
          label: NEXT_MOVE_COPY.accept,
          aria: `${NEXT_MOVE_COPY.accept}: ${player.nickname}`,
        }
      : { to: PATHS.deck, label: NEXT_MOVE_COPY.fixSky, aria: undefined }
    : {
        to: tradeProposalPath(focus.id),
        label: NEXT_MOVE_COPY.answer,
        aria: `${NEXT_MOVE_COPY.answer} allo scambio di ${player.nickname}`,
      }

  const meta = isChallenge
    ? `ricevuta ${daysAgoLabel(focus.receivedAt)}`
    : `${plural(focus.cardsOffered, 'carta', 'carte')} contro ${focus.cardsRequested}` +
      (focus.expiresAt
        ? ` · scade tra ${plural(daysUntil(focus.expiresAt), 'giorno', 'giorni')}`
        : '')

  const others: { icon: IconName; text: string; to: string; label: string }[] = []
  if (moreChallenges > 0)
    others.push({
      icon: 'sfide',
      text: NEXT_MOVE_COPY.moreChallenges(moreChallenges),
      to: PATHS.challenges,
      label: NEXT_MOVE_COPY.toChallenges,
    })
  if (moreTrades > 0)
    others.push({
      icon: 'scambi',
      text: NEXT_MOVE_COPY.moreTrades(moreTrades, !isChallenge),
      to: PATHS.trades,
      label: NEXT_MOVE_COPY.toTrades,
    })

  return (
    <TilePanel aria-label={NEXT_MOVE_COPY.title} className={className}>
      <div className={`flex flex-col pt-4 pb-5 ${compact ? 'px-4' : 'px-5'}`}>
        {/* Il titolo a linea con stretch ha flex-1: in una colonna crescerebbe in altezza */}
        <div className="flex">
          <LineTitle stretch textClassName={compact ? 'type-panel-title-m' : 'type-panel-title'}>
            {NEXT_MOVE_COPY.title}
          </LineTitle>
        </div>

        <p className="mt-4 type-label text-gold">
          {isChallenge ? NEXT_MOVE_COPY.challenge : NEXT_MOVE_COPY.trade}
        </p>
        <div className="mt-2 flex items-center gap-3">
          <PlayerAvatar player={player} size={48} />
          <div className="min-w-0 flex-1">
            <p className="type-row">
              <b>{player.nickname}</b>{' '}
              {isChallenge ? NEXT_MOVE_COPY.challenged : NEXT_MOVE_COPY.tradeOffer}
            </p>
            <p className="text-text-muted type-row-meta">{meta}</p>
          </div>
        </div>
        <GoldLink to={action.to} aria-label={action.aria} className="mt-4 w-full">
          {action.label}
        </GoldLink>

        {others.length > 0 && (
          <ul className="mt-4 flex flex-col gap-2 border-t border-line-soft pt-3">
            {others.map((o) => (
              <li key={o.to} className="flex items-center gap-2 text-text-soft type-meta">
                <Icon name={o.icon} size={16} className="shrink-0 text-gold" />
                <span className="min-w-0 flex-1">{o.text}</span>
                <Link
                  to={o.to}
                  className="hit-area relative text-gold-bright no-underline type-meta-strong hover:underline"
                >
                  {o.label} ›
                </Link>
              </li>
            ))}
          </ul>
        )}
      </div>
    </TilePanel>
  )
}
