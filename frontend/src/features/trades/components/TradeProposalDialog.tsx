import { useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router'
import { PATHS, newTradePath } from '@/app/paths'
import { GameCard } from '@/components/game/GameCard'
import { PlayerAvatar } from '@/components/game/PlayerAvatar'
import { Dialog } from '@/components/overlay/Dialog'
import { LoadingConstellation } from '@/components/progress/LoadingConstellation'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton, GoldLink } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import type { CardDefinition } from '@/features/cards/types'
import { useCatalog } from '@/features/cards/queries'
import type { TradeTableState } from '@/features/trades/components/TradeRow'
import { acceptTrade, declineTrade, fetchTrade } from '@/features/trades/api'
import { TRADES_COPY } from '@/features/trades/messages'
import { TRADES_KEY, refreshTrades } from '@/features/trades/queries'
import { tierSummary } from '@/features/trades/tradable'
import type { TradeCard, TradeDetail } from '@/features/trades/types'
import { ApiError } from '@/lib/http'

/** A che punto è la risposta: si decide, è andata, non si può più fare. */
type Phase =
  | { kind: 'answer' }
  /** Lo scambio com'era prima di accettare: dopo, la cache lo riscarica e le carte ricevute non sono più "nuove". */
  | { kind: 'done'; trade: TradeDetail }
  | { kind: 'gone'; reason: string | null }

/** Le carte di Luna e Venere sono femminili: "è tua", "metterla". */
const isFeminine = (card: CardDefinition) => card.planet === 'LUNA' || card.planet === 'VENERE'

/**
 * Una proposta ricevuta (tavola Scambi-Proposta), con le conseguenze già scritte: le carte che
 * ricevi e ti mancano, quelle che cedi per l'ultima volta. Accetta non chiede una seconda
 * conferma (le conseguenze sono qui). Dopo: lo scambio concluso (tavola Scambi-Completato),
 * oppure, se nel frattempo è cambiato qualcosa, perché non si può più fare e che nessuna carta
 * si è mossa (tavola Scambi-Errore).
 */
export function TradeProposalDialog({
  tradeId,
  onClose,
}: {
  tradeId: number
  onClose: () => void
}) {
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  const detail = useQuery({
    queryKey: [...TRADES_KEY, 'detail', tradeId],
    queryFn: ({ signal }) => fetchTrade(tradeId, signal),
  })
  const [phase, setPhase] = useState<Phase>({ kind: 'answer' })
  const [busy, setBusy] = useState<'accept' | 'decline' | null>(null)
  const [failed, setFailed] = useState(false)

  const trade = detail.data
  const label = trade ? `La proposta di ${trade.counterpart.nickname}` : 'Proposta di scambio'

  async function respond(kind: 'accept' | 'decline') {
    const snapshot = detail.data
    setBusy(kind)
    setFailed(false)
    try {
      await (kind === 'accept' ? acceptTrade(tradeId) : declineTrade(tradeId))
      await refreshTrades(queryClient)
      if (kind === 'accept' && snapshot) setPhase({ kind: 'done', trade: snapshot })
      else onClose()
    } catch (error) {
      if (error instanceof ApiError && error.status === 409) {
        setPhase({ kind: 'gone', reason: error.fieldErrors.reason?.[0] ?? null })
        await refreshTrades(queryClient)
      } else {
        setFailed(true)
      }
    } finally {
      setBusy(null)
    }
  }

  function counterPropose(current: TradeDetail) {
    const state: TradeTableState = {
      draft: { counterpart: current.counterpart, give: current.give, receive: current.receive },
      replaces: current.id,
    }
    navigate(newTradePath(current.counterpart.id), { state })
  }

  return (
    <Dialog label={label} onClose={onClose} className="max-w-[61rem]">
      <div className="px-6 pt-8 pb-7 md:px-10">
        {!trade ? (
          <div className="flex flex-col items-center gap-4 py-10 text-center">
            {detail.isError ? (
              <>
                <p className="text-text type-body">Non riesco ad aprire la proposta.</p>
                <GoldButton onClick={onClose} className="w-40">
                  Chiudi
                </GoldButton>
              </>
            ) : (
              <LoadingConstellation />
            )}
          </div>
        ) : phase.kind === 'done' ? (
          <Completed trade={phase.trade} onClose={onClose} />
        ) : phase.kind === 'gone' ? (
          <Gone trade={trade} reason={phase.reason} onClose={onClose} />
        ) : (
          <Answer
            trade={trade}
            busy={busy}
            failed={failed}
            onAccept={() => respond('accept')}
            onDecline={() => respond('decline')}
            onCounter={() => counterPropose(trade)}
          />
        )}
      </div>
    </Dialog>
  )
}

/** Un lato della proposta: titolo, a chi o da chi, la composizione per rarità e le carte. */
function ProposalSide({
  title,
  who,
  cards,
  tagFor,
}: {
  title: string
  who: string
  cards: TradeCard[]
  tagFor: (cardId: number) => { text: string; icon?: 'avviso' } | undefined
}) {
  const catalog = useCatalog()
  return (
    <section className="flex min-w-0 flex-col gap-3" aria-label={title}>
      <div className="flex items-end justify-between gap-3">
        <span className="flex flex-col">
          <span className="font-display text-[1.375rem] font-bold tracking-[0.06em] text-gold-bright uppercase">
            {title}
          </span>
          <span className="text-text-muted type-meta">{who}</span>
        </span>
        <span className="text-text-muted type-meta">
          {tierSummary(cards, catalog)
            .map((t) => t.text)
            .join(' · ')}
        </span>
      </div>
      <ul className="flex flex-wrap gap-3">
        {cards.map(({ cardId, quantity }) => {
          const card = catalog.byId.get(cardId)
          return (
            <li key={cardId}>
              <GameCard
                imageUrl={card?.imageUrl ?? null}
                label={card?.name ?? 'Carta'}
                aura={card?.tier}
                copies={quantity}
                tag={tagFor(cardId)}
              />
            </li>
          )
        })}
      </ul>
    </section>
  )
}

function Answer({
  trade,
  busy,
  failed,
  onAccept,
  onDecline,
  onCounter,
}: {
  trade: TradeDetail
  busy: 'accept' | 'decline' | null
  failed: boolean
  onAccept: () => void
  onDecline: () => void
  onCounter: () => void
}) {
  const { byId } = useCatalog()
  const who = trade.counterpart.nickname
  const lastCopies = trade.give
    .filter((c) => trade.consequences.lastCopy.has(c.cardId))
    .map((c) => byId.get(c.cardId)?.name)
    .filter((name): name is string => !!name)

  return (
    <div className="flex flex-col gap-6">
      <header className="flex items-center gap-4 pr-12">
        <PlayerAvatar player={trade.counterpart} size={64} />
        <span className="flex flex-col gap-1">
          <h2 className="text-text type-h1-m md:type-h1">La proposta di {who}</h2>
          <span className="flex items-center gap-1.5 text-text-muted type-meta">
            <Icon name="scadenza" size={14} />
            {TRADES_COPY.receivedAgo(trade.createdAt)}
          </span>
        </span>
      </header>

      <div className="grid items-center gap-6 md:grid-cols-[minmax(0,1fr)_auto_minmax(0,1fr)]">
        <ProposalSide
          title={TRADES_COPY.give}
          who={`a ${who}`}
          cards={trade.give}
          tagFor={(id) =>
            trade.consequences.lastCopy.has(id)
              ? { text: 'Ultima copia', icon: 'avviso' }
              : undefined
          }
        />
        <span
          aria-hidden="true"
          className="mx-auto flex size-14 items-center justify-center rounded-full bg-bg-deep/70 text-gold-bright inset-ring inset-ring-gold/50"
        >
          <Icon name="scambi" size={24} />
        </span>
        <ProposalSide
          title={TRADES_COPY.receive}
          who={`da ${who}`}
          cards={trade.receive}
          tagFor={(id) => (trade.consequences.newForMe.has(id) ? { text: 'Ti manca' } : undefined)}
        />
      </div>

      {lastCopies.length > 0 && (
        <p className="flex items-start gap-2 border-t border-line-soft pt-4 text-text type-body">
          <Icon name="avviso" size={18} className="mt-0.5 shrink-0 text-warning" />
          <span>
            Cedi l&apos;ultima copia di <b>{lastCopies.join(', ')}</b>: sparirà dalla tua
            collezione.
          </span>
        </p>
      )}
      {failed && <FormAlert>{TRADES_COPY.actionFailed}</FormAlert>}

      <div className="flex flex-wrap items-center gap-3">
        <TertiaryButton tone="risk" icon="chiudi" onClick={onDecline} disabled={busy !== null}>
          Rifiuta
        </TertiaryButton>
        <span className="ml-auto flex flex-wrap gap-3">
          <SecondaryButton onClick={onCounter} disabled={busy !== null} className="w-52">
            Controproponi
          </SecondaryButton>
          <GoldButton
            onClick={onAccept}
            busy={busy === 'accept'}
            disabled={busy !== null}
            className="w-60"
          >
            Accetta lo scambio
          </GoldButton>
        </span>
      </div>
    </div>
  )
}

/** Scambio concluso (tavola Scambi-Completato): le carte arrivate e cosa hai dato. */
function Completed({ trade, onClose }: { trade: TradeDetail; onClose: () => void }) {
  const { byId } = useCatalog()
  const received = trade.receive
    .map((c) => byId.get(c.cardId))
    .filter((card): card is CardDefinition => !!card)
  const single = received.length === 1 ? received[0] : null
  const title = single
    ? `${single.name} è ${isFeminine(single) ? 'tua' : 'tuo'}`
    : 'Le carte sono tue'
  const text = single
    ? `È nella tua Collezione. Puoi ${isFeminine(single) ? 'metterla' : 'metterlo'} nel tuo Cielo.`
    : 'Sono nella tua Collezione. Puoi metterle nel tuo Cielo.'

  return (
    <div className="flex flex-col items-center gap-5 text-center">
      <p className="type-eyebrow tracking-[0.12em] text-gold uppercase">
        Scambio concluso con {trade.counterpart.nickname}
      </p>
      <ul className="flex flex-wrap justify-center gap-4">
        {received.map((card) => (
          <li key={card.id}>
            <GameCard
              size={single ? 'l' : 'm'}
              imageUrl={card.imageUrl}
              label={card.name}
              aura={card.tier}
              isNew={trade.consequences.newForMe.has(card.id)}
            />
          </li>
        ))}
      </ul>
      <h2 className="text-text type-h1-m md:type-h1">{title}</h2>
      <p className="text-text type-body">{text}</p>
      <p className="flex items-center gap-3 text-text-muted type-meta">
        Hai dato
        {trade.give.map(({ cardId }) => {
          const card = byId.get(cardId)
          return (
            <GameCard
              key={cardId}
              size="xs"
              imageUrl={card?.imageUrl ?? null}
              label={card?.name ?? 'Carta'}
            />
          )
        })}
      </p>
      <div className="mt-2 flex flex-wrap justify-center gap-3">
        <SecondaryButton onClick={onClose} className="w-56">
          Torna agli scambi
        </SecondaryButton>
        <GoldLink to={PATHS.collection} className="w-64">
          Vedi nella Collezione
        </GoldLink>
      </div>
    </div>
  )
}

/** Perché non si può più fare, per il giocatore. */
function goneReason(reason: string | null, who: string): string {
  switch (reason) {
    case 'WITHDRAWN':
      return `${who} ha ritirato la proposta.`
    case 'EXPIRED':
      return 'La proposta è scaduta.'
    case 'NO_LONGER_FRIENDS':
      return `Tu e ${who} non siete più amici: gli scambi si fanno solo tra amici.`
    case 'CARD_NO_LONGER_AVAILABLE':
      return 'Una carta dello scambio non è più disponibile.'
    default:
      return 'La proposta non è più in attesa.'
  }
}

/** Lo scambio non si può più fare (tavola Scambi-Errore): il motivo e che nessuna carta si è mossa. */
function Gone({
  trade,
  reason,
  onClose,
}: {
  trade: TradeDetail
  reason: string | null
  onClose: () => void
}) {
  const { byId } = useCatalog()
  const who = trade.counterpart.nickname
  const mine = trade.give.map((c) => byId.get(c.cardId)?.name).filter(Boolean)
  // Non più amici: un'altra proposta sarebbe rifiutata (gli scambi sono solo tra amici)
  const canProposeAgain = reason !== 'NO_LONGER_FRIENDS'
  return (
    <div className="flex flex-col gap-5">
      <h2 className="flex items-center gap-3 pr-12 text-text type-h1-m md:type-h1">
        <Icon name="avviso" size={24} className="shrink-0 text-warning" />
        Lo scambio non si può più fare
      </h2>
      <p className="text-text type-body">
        {goneReason(reason, who)}
        <br />
        <b>Nessuna carta si è mossa:</b> {mine.join(' e ')}{' '}
        {mine.length === 1 ? 'è ancora tua.' : 'sono ancora tue.'}
      </p>
      <div className="flex flex-wrap items-center justify-between gap-4">
        {canProposeAgain && (
          <Link
            to={newTradePath(trade.counterpart.id)}
            state={{ draft: { counterpart: trade.counterpart, give: [], receive: [] } }}
            className="hit-area relative text-gold-bright no-underline type-meta-strong hover:underline"
          >
            Proponi un altro scambio a {who}
          </Link>
        )}
        <GoldButton onClick={onClose} className="ml-auto w-40">
          Chiudi
        </GoldButton>
      </div>
    </div>
  )
}
