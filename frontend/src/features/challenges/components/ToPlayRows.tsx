import { MEDIA } from '@/config/breakpoints'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { PATHS, playChallengePath } from '@/app/paths'
import { CardFan } from '@/components/game/CardFan'
import { DeckValidity } from '@/components/game/DeckValidity'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldLink } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import { cardThumb } from '@/features/cards/thumb'
import { CHALLENGES_COPY, challengeTiming } from '@/features/challenges/messages'
import type { Challenge } from '@/features/challenges/types'
import type { Deck } from '@/features/decks/types'
import { PlayerName } from '@/features/player/components/PlayerName'

/**
 * In cima alle sfide ricevute, ferma mentre la lista scorre: con quale Cielo rispondi (vale per
 * tutte) e che il mazzo dell'avversario resta nascosto fino al Rotolo (D-014). Se il Cielo non
 * è valido lo dice: le sfide non si possono accettare finché non lo correggi.
 */
export function PlayWithBar({ deck }: { deck: Deck | null }) {
  return (
    <div className="flex flex-wrap items-center gap-x-4 gap-y-2 pt-3 pb-2">
      <span className="type-eyebrow tracking-[0.1em] text-gold uppercase">
        {CHALLENGES_COPY.playWith}
      </span>
      {deck ? (
        <span className="flex items-center gap-3">
          <CardFan cards={deck.cards.map(cardThumb)} cardWidth={24} step={9} />
          <span className="text-text type-body-strong">{deck.name}</span>
          <span className="type-meta">
            <DeckValidity valid={deck.valid} />
          </span>
        </span>
      ) : (
        <span className="text-text type-body-strong">{CHALLENGES_COPY.yourSky}</span>
      )}
      {deck && !deck.valid && (
        <span className="flex items-center gap-1.5 font-extrabold text-warning type-meta">
          <Icon name="avviso" size={16} />
          {CHALLENGES_COPY.deckProblems(deck.problemCount)}
        </span>
      )}
      <span className="basis-full text-text-muted type-meta">{CHALLENGES_COPY.hiddenDeckAll}</span>
    </div>
  )
}

/** Proprietà di {@link ReceivedChallengeRow}. */
export interface ReceivedChallengeRowProps {
  challenge: Challenge
  /** Il tuo Cielo: se non è valido, al posto di "Accetta e gioca" c'è "Correggi il Cielo". */
  deck: Deck | null
  onDecline: () => void
  declining: boolean
  error?: string
}

/**
 * Una sfida ricevuta (tavola Sfide), come riga del pannello "Sfide ricevute" (il titolo dice già
 * cos'è): chi ti sfida, quando è arrivata e quando scade, "Rifiuta" e "Accetta e gioca" (o "Correggi il Cielo" se il Cielo non è valido).
 */
export function ReceivedChallengeRow({
  challenge,
  deck,
  onDecline,
  declining,
  error,
}: ReceivedChallengeRowProps) {
  const { opponent } = challenge
  const invalid = deck?.valid === false
  const isPhone = !useMediaQuery(MEDIA.tablet)
  return (
    // relative: i testi per gli screen reader restano dentro la lista che scorre
    <li className="relative flex flex-wrap items-center gap-x-4 gap-y-3 border-t border-line-soft py-4 max-sm:gap-x-3 max-sm:py-3">
      <PlayerAvatar player={opponent} size={44} />
      <span className="flex min-w-0 flex-1 flex-col">
        <PlayerName nickname={opponent.nickname} />
        <span className="flex items-center gap-1.5 text-text-muted type-meta">
          <Icon name="scadenza" size={14} />
          {challengeTiming(challenge, 'ricevuta')}
        </span>
      </span>
      {/* Telefono: Rifiuta e Accetta sulla stessa riga, Accetta largo quanto resta */}
      <span className="ml-auto flex flex-wrap items-center gap-3 max-sm:w-full max-sm:flex-nowrap max-sm:justify-end max-sm:gap-2">
        <TertiaryButton
          size={isPhone ? 's' : 'm'}
          tone="risk"
          icon="chiudi"
          onClick={onDecline}
          disabled={declining}
          aria-label={`${CHALLENGES_COPY.decline} la sfida di ${opponent.nickname}`}
        >
          {CHALLENGES_COPY.decline}
        </TertiaryButton>
        {invalid ? (
          <GoldLink
            to={PATHS.deck}
            className="w-52 max-sm:w-auto max-sm:min-w-0 max-sm:flex-1 max-sm:px-3"
          >
            {CHALLENGES_COPY.fixSky}
          </GoldLink>
        ) : (
          <GoldLink
            to={playChallengePath(challenge.id)}
            aria-label={`${CHALLENGES_COPY.accept}: ${opponent.nickname}`}
            className="w-52 max-sm:w-auto max-sm:min-w-0 max-sm:flex-1 max-sm:px-3"
          >
            {CHALLENGES_COPY.accept}
          </GoldLink>
        )}
      </span>
      {error && (
        <div className="basis-full">
          <FormAlert>{error}</FormAlert>
        </div>
      )}
    </li>
  )
}
