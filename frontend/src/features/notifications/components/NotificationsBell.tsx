import { useEffect, useId, useRef, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { TilePanel } from '@/components/panels/TilePanel'
import { Badge } from '@/components/ui/Badge'
import { Icon } from '@/components/ui/Icon'
import { challengesQuery } from '@/features/challenges/queries'
import {
  notificationsFrom,
  KEEP_DAYS,
  readRemoved,
  readSeen,
  writeRemoved,
  writeSeen,
  type GameNotification,
} from '@/features/notifications/feed'
import { friendRequestsQuery } from '@/features/friends/queries'
import { tradesQuery } from '@/features/trades/queries'
import { daysAgoLabel, parseApiDate } from '@/lib/dates'
import { usePresence } from '@/hooks/usePresence'

/** Proprietà di {@link NotificationsBell}. */
export interface NotificationsBellProps {
  playerId: number
  density: 'desktop' | 'mobile'
}

const DAY_MS = 24 * 60 * 60 * 1000

/**
 * La campanella e il suo pannello (tavola Notifiche): si apre sotto la campanella, sopra la
 * pagina in cui sei, senza cambiare pagina. Il pannello è corto e la lista scorre dentro.
 * Da leggere e lette si distinguono (fondo, rombo, testo); in cima "Segna tutte come lette", in
 * fondo "Rimuovi le lette", su ogni riga la × per toglierla. Restano solo gli ultimi 7 giorni,
 * così la lista non cresce all'infinito. Il numero sulla campanella conta le da leggere. Le
 * notifiche vengono dalle sfide e dagli scambi veri; lette e rimosse si ricordano su questo
 * dispositivo finché il backend non ha le sue notifiche.
 */
export function NotificationsBell({ playerId, density }: NotificationsBellProps) {
  const toPlayQ = useQuery(challengesQuery('TO_PLAY'))
  const sentQ = useQuery(challengesQuery('SENT'))
  const receivedQ = useQuery(tradesQuery('RECEIVED'))
  const closedQ = useQuery(tradesQuery('CLOSED'))
  const friendsQ = useQuery(friendRequestsQuery('RECEIVED'))
  // "Adesso" è l'ora dell'ultimo aggiornamento dei dati (niente orologio durante il disegno)
  const now = Math.max(
    toPlayQ.dataUpdatedAt,
    sentQ.dataUpdatedAt,
    receivedQ.dataUpdatedAt,
    closedQ.dataUpdatedAt,
    friendsQ.dataUpdatedAt,
  )
  const [seen, setSeen] = useState(() => readSeen(playerId))
  const [removed, setRemoved] = useState(() => readRemoved(playerId))
  // Nel pannello: le notifiche degli ultimi 7 giorni che il giocatore non ha rimosso
  const items = notificationsFrom(
    toPlayQ.data ?? [],
    sentQ.data ?? [],
    receivedQ.data ?? [],
    closedQ.data ?? [],
    friendsQ.data ?? [],
  ).filter((n) => !removed.has(n.id) && now - parseApiDate(n.at) < KEEP_DAYS * DAY_MS)
  const unread = items.filter((n) => !seen.has(n.id)).length
  const readIds = items.filter((n) => seen.has(n.id)).map((n) => n.id)

  const [open, setOpen] = useState(false)
  const pop = usePresence(open)
  // L'ora di apertura divide "Oggi" e "Precedenti" (fissata nel clic, non durante il disegno)
  const [openedAt, setOpenedAt] = useState(0)
  const root = useRef<HTMLDivElement>(null)
  const trigger = useRef<HTMLButtonElement>(null)
  const panelId = useId()

  useEffect(() => {
    if (!open) return
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setOpen(false)
        trigger.current?.focus()
      }
    }
    const onDown = (e: PointerEvent) => {
      if (!root.current?.contains(e.target as Node)) setOpen(false)
    }
    document.addEventListener('keydown', onKey)
    document.addEventListener('pointerdown', onDown)
    return () => {
      document.removeEventListener('keydown', onKey)
      document.removeEventListener('pointerdown', onDown)
    }
  }, [open])

  const mark = (ids: string[]) => {
    const next = new Set(seen)
    ids.forEach((id) => next.add(id))
    setSeen(next)
    writeSeen(playerId, next)
  }
  const remove = (ids: string[]) => {
    const next = new Set(removed)
    ids.forEach((id) => next.add(id))
    setRemoved(next)
    writeRemoved(playerId, next)
  }

  const today = items.filter((n) => openedAt - parseApiDate(n.at) < DAY_MS)
  const older = items.filter((n) => openedAt - parseApiDate(n.at) >= DAY_MS)
  const desktop = density === 'desktop'
  const label =
    unread === 0 ? 'Notifiche' : `Notifiche, ${unread} ${unread === 1 ? 'non letta' : 'non lette'}`

  // Da leggere: fondo appena più chiaro, rombo d'oro e testo pieno; lette: spente. Ogni riga è
  // separata dalla successiva da un filo, e ha la × per toglierla dal pannello.
  const row = (n: GameNotification) => {
    const isNew = !seen.has(n.id)
    return (
      <li
        key={n.id}
        className={`flex items-center gap-2.5 border-t border-line-soft py-3 pr-2 pl-3 first:border-t-0 ${isNew ? 'bg-surface-2/55' : ''}`}
      >
        <span aria-hidden="true" className="flex h-5 w-2 shrink-0 items-center justify-center">
          {isNew && <span className="size-1.5 rotate-45 bg-gold-bright" />}
        </span>
        <Icon
          name={n.icon}
          size={18}
          className={`shrink-0 ${isNew ? 'text-gold' : 'text-text-muted'}`}
        />
        <span className="flex min-w-0 flex-1 flex-col gap-1">
          <span className={`type-meta ${isNew ? 'text-text' : 'text-text-muted'}`}>
            <b className={isNew ? 'text-text' : 'text-text-soft'}>{n.who}</b> {n.text}
            {isNew && <span className="sr-only"> (da leggere)</span>}
          </span>
          <span className="flex items-center justify-between gap-3">
            <span className="text-text-muted type-caption">{daysAgoLabel(n.at)}</span>
            {n.action && (
              <Link
                to={n.action.to}
                onClick={() => {
                  mark([n.id])
                  setOpen(false)
                }}
                className="text-gold-bright no-underline type-meta-strong hover:underline"
              >
                {n.action.label} ›
              </Link>
            )}
          </span>
        </span>
        <button
          type="button"
          onClick={() => remove([n.id])}
          aria-label={`Rimuovi la notifica: ${n.who} ${n.text}`}
          title="Rimuovi"
          className="flex size-7 shrink-0 cursor-pointer items-center justify-center rounded-full border-0 bg-transparent text-text-muted hover:bg-surface-3/70 hover:text-text"
        >
          <Icon name="chiudi" size={14} />
        </button>
      </li>
    )
  }

  const group = (title: string, list: GameNotification[]) =>
    list.length > 0 && (
      <li key={title}>
        <p className="px-3 pt-3 pb-1.5 type-eyebrow tracking-[0.1em] text-gold uppercase">
          {title}
        </p>
        <ul className="border-y border-line-soft">{list.map(row)}</ul>
      </li>
    )

  return (
    <div ref={root} className="relative">
      <button
        ref={trigger}
        type="button"
        aria-label={label}
        aria-expanded={open}
        aria-controls={panelId}
        onClick={(e) => {
          setOpenedAt(e.timeStamp + performance.timeOrigin)
          setOpen((v) => !v)
        }}
        className={`relative flex cursor-pointer items-center justify-center rounded-full border-0 bg-transparent text-text-muted hover:text-text ${desktop ? 'size-10' : 'size-8'}`}
      >
        <Icon name="notifiche" size={20} />
        {unread > 0 && (
          <Badge
            count={unread}
            variant="bell"
            className={`absolute ${desktop ? 'top-1.5 right-1.25' : 'top-px right-0'}`}
          />
        )}
      </button>

      {pop.mounted && (
        <TilePanel
          solid
          as="div"
          className={`tile-panel--scroll z-60 flex max-h-[min(34rem,calc(100dvh-6rem))] flex-col shadow-[0_1rem_2rem_rgba(0,0,0,0.45)] ${desktop ? 'absolute top-[calc(100%+1.6875rem)] -right-3 w-[24rem]' : 'fixed top-[calc(var(--shell-top)+0.75rem)] right-3 left-3'} origin-top-right ${pop.closing ? 'pointer-events-none motion-safe:animate-pop-out' : 'motion-safe:animate-pop-in'}`}
        >
          <section
            id={panelId}
            aria-label="Notifiche"
            className="flex min-h-0 flex-1 flex-col pt-4 pb-2"
          >
            <div className="flex shrink-0 items-center justify-between gap-4 px-5 pb-2">
              <h2 className="font-display text-[1.125rem] font-bold tracking-[0.06em] text-text uppercase">
                Notifiche
              </h2>
              {unread > 0 && (
                <button
                  type="button"
                  onClick={() => mark(items.map((n) => n.id))}
                  className="cursor-pointer border-0 bg-transparent p-0 text-gold-bright type-meta-strong hover:underline"
                >
                  Segna tutte come lette
                </button>
              )}
            </div>
            {items.length === 0 ? (
              <div className="flex flex-col items-center gap-2 px-6 py-10 text-center">
                <Icon name="luna" size={32} className="text-gold/70" />
                <p className="text-text type-body-strong">Nessuna notifica</p>
                <p className="text-text-muted type-meta">
                  Qui trovi sfide, partite e scambi degli ultimi {KEEP_DAYS} giorni.
                </p>
              </div>
            ) : (
              <ul className="min-h-0 flex-1 overflow-y-auto overscroll-contain px-2 pb-1">
                {group('Oggi', today)}
                {group(`Ultimi ${KEEP_DAYS} giorni`, older)}
              </ul>
            )}
            {readIds.length > 0 && (
              <div className="flex shrink-0 justify-end border-t border-line-soft px-5 pt-2.5">
                <button
                  type="button"
                  onClick={() => remove(readIds)}
                  className="cursor-pointer border-0 bg-transparent p-0 text-text-soft type-meta-strong hover:text-text hover:underline"
                >
                  Rimuovi le lette ({readIds.length})
                </button>
              </div>
            )}
          </section>
        </TilePanel>
      )}
    </div>
  )
}
