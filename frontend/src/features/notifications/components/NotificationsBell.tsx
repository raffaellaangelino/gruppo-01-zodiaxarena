import { useEffect, useId, useRef, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { TilePanel } from '@/components/panels/TilePanel'
import { Badge } from '@/components/ui/Badge'
import { Icon } from '@/components/ui/Icon'
import { challengesQuery } from '@/features/challenges/queries'
import {
  notificationsFrom,
  readSeen,
  writeSeen,
  type GameNotification,
} from '@/features/notifications/feed'
import { tradesQuery } from '@/features/trades/queries'
import { daysAgoLabel, parseApiDate } from '@/lib/dates'

/** Proprietà di {@link NotificationsBell}. */
export interface NotificationsBellProps {
  playerId: number
  density: 'desktop' | 'mobile'
}

const DAY_MS = 24 * 60 * 60 * 1000

/**
 * La campanella e il suo pannello (tavola Notifiche): si apre sotto la campanella, sopra la
 * pagina in cui sei, senza cambiare pagina. Il pannello è corto e la lista scorre dentro; in
 * cima "Segna tutte come lette". Ogni notifica ha l'azione che serve; toccarla la segna letta.
 * Il numero sulla campanella conta le non lette. Le notifiche vengono dalle sfide e dagli scambi
 * veri; "letta" si ricorda su questo dispositivo finché il backend non ha le sue notifiche.
 */
export function NotificationsBell({ playerId, density }: NotificationsBellProps) {
  const toPlay = useQuery(challengesQuery('TO_PLAY')).data ?? []
  const sent = useQuery(challengesQuery('SENT')).data ?? []
  const received = useQuery(tradesQuery('RECEIVED')).data ?? []
  const closed = useQuery(tradesQuery('CLOSED')).data ?? []
  const items = notificationsFrom(toPlay, sent, received, closed)
  const [seen, setSeen] = useState(() => readSeen(playerId))
  const unread = items.filter((n) => !seen.has(n.id)).length

  const [open, setOpen] = useState(false)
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

  const today = items.filter((n) => openedAt - parseApiDate(n.at) < DAY_MS)
  const older = items.filter((n) => openedAt - parseApiDate(n.at) >= DAY_MS)
  const desktop = density === 'desktop'
  const label =
    unread === 0 ? 'Notifiche' : `Notifiche, ${unread} ${unread === 1 ? 'non letta' : 'non lette'}`

  const row = (n: GameNotification) => {
    const isNew = !seen.has(n.id)
    return (
      <li
        key={n.id}
        className="flex items-start gap-2.5 rounded-thumb px-3 py-3 hover:bg-surface-2/50"
      >
        <span aria-hidden="true" className="flex h-5 w-2 shrink-0 items-center justify-center">
          {isNew && <span className="size-1.5 rotate-45 bg-gold-bright" />}
        </span>
        <Icon name={n.icon} size={18} className="mt-0.5 shrink-0 text-text-muted" />
        <span className="flex min-w-0 flex-1 flex-col gap-0.5">
          <span className={`type-meta ${isNew ? 'text-text' : 'text-text-soft'}`}>
            <b className="text-text">{n.who}</b> {n.text}
            {isNew && <span className="sr-only"> (nuova)</span>}
          </span>
          <span className="text-text-muted type-caption">{daysAgoLabel(n.at)}</span>
        </span>
        {n.action && (
          <Link
            to={n.action.to}
            onClick={() => {
              mark([n.id])
              setOpen(false)
            }}
            className="shrink-0 self-center text-gold-bright no-underline type-meta-strong hover:underline"
          >
            {n.action.label} ›
          </Link>
        )}
      </li>
    )
  }

  const group = (title: string, list: GameNotification[]) =>
    list.length > 0 && (
      <li key={title}>
        <p className="px-3 pt-2 pb-1 type-eyebrow tracking-[0.1em] text-gold uppercase">{title}</p>
        <ul>{list.map(row)}</ul>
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

      {open && (
        <TilePanel
          as="div"
          className={`tile-panel--scroll z-60 flex max-h-[min(34rem,calc(100dvh-6rem))] flex-col shadow-[0_1rem_2rem_rgba(0,0,0,0.45)] ${desktop ? 'absolute top-[calc(100%+0.875rem)] -right-3 w-[24rem]' : 'fixed top-[calc(var(--shell-top)+0.5rem)] right-3 left-3'}`}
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
                  Sfide, partite e scambi che ti riguardano compariranno qui.
                </p>
              </div>
            ) : (
              <ul className="min-h-0 flex-1 overflow-y-auto overscroll-contain border-t border-line-soft px-3 pt-1">
                {group('Oggi', today)}
                {group('Precedenti', older)}
              </ul>
            )}
          </section>
        </TilePanel>
      )}
    </div>
  )
}
