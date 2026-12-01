import { useEffect, useRef, useState, type PointerEvent } from 'react'
import { createPortal } from 'react-dom'
import { CARD_BACK_LARGE } from '@/components/game/cardBack'
import { Icon } from '@/components/ui/Icon'
import { SecondaryButton } from '@/components/ui/SecondaryButton'

/** Una carta da ispezionare: l'illustrazione grande e il nome. */
export interface InspectableCard {
  src: string
  alt: string
}

/** Proprietà di {@link CardInspector}. */
export interface CardInspectorProps {
  cards: InspectableCard[]
  index: number
  onIndexChange: (index: number) => void
  onClose: () => void
  /** Dorso mostrato girando la carta (predefinito il dorso standard ad alta risoluzione). */
  back?: string
}

/** Quanto si inclina la carta seguendo il puntatore, in gradi. */
const TILT = 12
/** Tra un cambio di carta con la rotella e il successivo, in ms. */
const WHEEL_PAUSE = 450

/**
 * Ispettore di una carta, a schermo intero sopra la pagina: la carta grande si inclina seguendo il
 * puntatore con un riflesso di luce, toccarla (o "Gira") la volta per vedere il dorso. Con le
 * frecce, la tastiera (← →), la rotella o uno scorrimento del dito si passa alle altre carte; Esc,
 * la × o un clic sul fondo chiudono. Con "riduci movimento" niente inclinazione e la carta si gira
 * senza rotazione. Nato per la landing, pensato anche per la Collezione.
 */
export function CardInspector({
  cards,
  index,
  onIndexChange,
  onClose,
  back = CARD_BACK_LARGE,
}: CardInspectorProps) {
  const [flipped, setFlipped] = useState(false)
  const [tilt, setTilt] = useState({ x: 0, y: 0, light: 50 })
  const root = useRef<HTMLDialogElement>(null)
  const closeButton = useRef<HTMLButtonElement>(null)
  const card = cards[index]
  const many = cards.length > 1

  const go = (step: number) => {
    setFlipped(false)
    setTilt({ x: 0, y: 0, light: 50 })
    onIndexChange((index + step + cards.length) % cards.length)
  }

  // Aperto: fuoco sulla ×, pagina sotto ferma; chiuso: il fuoco torna dove era
  useEffect(() => {
    const before = document.activeElement as HTMLElement | null
    closeButton.current?.focus()
    const overflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.body.style.overflow = overflow
      before?.focus()
    }
  }, [])

  // Tastiera, rotella e scorrimento del dito (ascoltati sul dialogo; di nuovo a ogni carta)
  useEffect(() => {
    const el = root.current
    if (!el) return
    const step = (n: number) => {
      setFlipped(false)
      setTilt({ x: 0, y: 0, light: 50 })
      onIndexChange((index + n + cards.length) % cards.length)
    }
    let lastWheel = 0
    let startX: number | null = null
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose()
      else if (e.key === 'ArrowRight' && many) step(1)
      else if (e.key === 'ArrowLeft' && many) step(-1)
      else if (e.key === 'f' || e.key === 'F') setFlipped((v) => !v)
    }
    const onWheel = (e: WheelEvent) => {
      e.preventDefault()
      if (!many || Math.abs(e.deltaY) < 20 || e.timeStamp - lastWheel < WHEEL_PAUSE) return
      lastWheel = e.timeStamp
      step(e.deltaY > 0 ? 1 : -1)
    }
    const onDown = (e: globalThis.PointerEvent) => {
      if (e.pointerType !== 'mouse') startX = e.clientX
    }
    const onUp = (e: globalThis.PointerEvent) => {
      if (startX === null) return
      const dx = e.clientX - startX
      startX = null
      if (many && Math.abs(dx) > 50) step(dx < 0 ? 1 : -1)
    }
    document.addEventListener('keydown', onKey)
    el.addEventListener('wheel', onWheel, { passive: false })
    el.addEventListener('pointerdown', onDown)
    el.addEventListener('pointerup', onUp)
    return () => {
      document.removeEventListener('keydown', onKey)
      el.removeEventListener('wheel', onWheel)
      el.removeEventListener('pointerdown', onDown)
      el.removeEventListener('pointerup', onUp)
    }
  }, [index, cards.length, many, onClose, onIndexChange])

  const onMove = (e: PointerEvent<HTMLButtonElement>) => {
    if (e.pointerType !== 'mouse' || window.matchMedia('(prefers-reduced-motion: reduce)').matches)
      return
    const r = e.currentTarget.getBoundingClientRect()
    const px = (e.clientX - r.left) / r.width
    const py = (e.clientY - r.top) / r.height
    setTilt({ x: (px - 0.5) * 2 * TILT, y: (0.5 - py) * 2 * TILT, light: px * 100 })
  }

  const roundButton =
    'flex size-12 cursor-pointer items-center justify-center rounded-full border-0 bg-medallion-core text-gold-bright inset-ring inset-ring-gold transition-colors hover:bg-surface-2 disabled:cursor-default disabled:opacity-40'

  return createPortal(
    // Il fondo chiude al clic; da tastiera Esc e la ×
    // oxlint-disable-next-line jsx-a11y/click-events-have-key-events, jsx-a11y/no-noninteractive-element-interactions
    <dialog
      ref={root}
      open
      aria-modal="true"
      aria-label={`Carta: ${card.alt}`}
      onClick={(e) => e.target === e.currentTarget && onClose()}
      className="fixed inset-0 z-90 m-0 flex h-dvh max-h-none w-full max-w-none flex-col items-center justify-center gap-6 border-0 bg-bg-deep/92 p-4 text-text backdrop-blur-glass motion-safe:animate-[za-enter_var(--za-dur-base)_var(--za-ease-out)_both]"
    >
      <button
        ref={closeButton}
        type="button"
        aria-label="Chiudi"
        onClick={onClose}
        className={`absolute top-4 right-4 ${roundButton}`}
      >
        <Icon name="chiudi" size={20} />
      </button>

      <p className="type-eyebrow tracking-[0.14em] text-gold uppercase" aria-live="polite">
        {card.alt}
        {many && ` · ${index + 1} di ${cards.length}`}
      </p>

      <div className="flex items-center gap-4 sm:gap-8">
        {many && (
          <button
            type="button"
            aria-label="Carta precedente"
            onClick={() => go(-1)}
            className={`max-sm:hidden ${roundButton}`}
          >
            <Icon name="indietro" size={20} />
          </button>
        )}

        {/* La carta: si inclina col puntatore, toccandola si gira */}
        {/* L'entrata sul contenitore: l'animazione lascerebbe fisso il transform della carta */}
        <div key={index} className="[perspective:1400px] motion-safe:animate-pop-in">
          <button
            type="button"
            aria-label={flipped ? 'Mostra il fronte' : 'Mostra il dorso'}
            aria-pressed={flipped}
            onClick={() => setFlipped((v) => !v)}
            onPointerMove={onMove}
            onPointerLeave={() => setTilt({ x: 0, y: 0, light: 50 })}
            className="relative block aspect-[5/7] h-[min(70svh,42rem)] cursor-pointer border-0 bg-transparent p-0 transition-transform duration-150 ease-out [transform-style:preserve-3d]"
            style={{ transform: `rotateX(${tilt.y}deg) rotateY(${tilt.x}deg)` }}
          >
            <span
              className="absolute inset-0 block transition-transform duration-700 ease-(--za-ease-pop) [transform-style:preserve-3d] motion-reduce:transition-none"
              style={{ transform: flipped ? 'rotateY(180deg)' : 'none' }}
            >
              <span className="absolute inset-0 overflow-hidden rounded-[4.5%] shadow-[0_30px_80px_rgba(0,0,0,0.8)] [backface-visibility:hidden]">
                <img src={card.src} alt={card.alt} className="block size-full object-cover" />
                {/* Riflesso di luce che segue il puntatore */}
                <span
                  aria-hidden="true"
                  className="pointer-events-none absolute inset-0 mix-blend-soft-light"
                  style={{
                    background: `radial-gradient(circle at ${tilt.light}% 30%, rgba(255,255,255,0.35), rgba(255,255,255,0) 55%)`,
                  }}
                />
              </span>
              <span className="absolute inset-0 [transform:rotateY(180deg)] overflow-hidden rounded-[4.5%] shadow-[0_30px_80px_rgba(0,0,0,0.8)] [backface-visibility:hidden]">
                <img src={back} alt="Dorso della carta" className="block size-full object-cover" />
              </span>
            </span>
          </button>
        </div>

        {many && (
          <button
            type="button"
            aria-label="Carta successiva"
            onClick={() => go(1)}
            className={`max-sm:hidden ${roundButton}`}
          >
            <Icon name="avanti" size={20} />
          </button>
        )}
      </div>

      <div className="flex flex-wrap items-center justify-center gap-3">
        <SecondaryButton onClick={() => setFlipped((v) => !v)} className="w-48">
          {flipped ? 'Mostra il fronte' : 'Gira la carta'}
        </SecondaryButton>
      </div>
      <p className="text-text-muted type-caption max-sm:hidden">
        Muovi il puntatore sulla carta per inclinarla · ← → o la rotella per le altre · Esc per
        chiudere
      </p>
      <p className="text-text-muted type-caption sm:hidden">
        Tocca la carta per girarla · scorri per le altre
      </p>
    </dialog>,
    document.body,
  )
}
