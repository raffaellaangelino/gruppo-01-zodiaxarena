import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react'
import { Icon } from '@/components/ui/Icon'
import { Medallion } from '@/components/ui/Medallion'

/** Proprietà di {@link CardRow}. */
export interface CardRowProps {
  /** Nome della fila per le frecce ("Sole"): "Carte precedenti di Sole". */
  label: string
  /** Le posizioni dell'album (`<li>`). */
  children: ReactNode
}

/** Spostamento oltre il quale un trascinamento con il mouse non è più un clic sulla carta. */
const DRAG_THRESHOLD = 6

/**
 * Una fila dell'album (un pianeta, gli Ascendenti): sei carte grandi alla volta su desktop, le
 * altre a destra. Si scorre con le frecce ai lati (una pagina alla volta, allineata a una carta,
 * nascoste all'inizio e alla fine), con il trackpad o Shift + rotellina e trascinando con il mouse,
 * liberamente; con il dito le carte si fermano allineate (scroll snap solo sui touch). Nessuna barra di scorrimento: si capisce dalle carte
 * tagliate al bordo. In verticale la fila non scorre mai (la carta che si alza al passaggio del
 * mouse ha il suo spazio sopra e sotto).
 */
export function CardRow({ label, children }: CardRowProps) {
  const scroller = useRef<HTMLUListElement>(null)
  const [edges, setEdges] = useState({ start: true, end: true })

  const update = useCallback(() => {
    const el = scroller.current
    if (!el) return
    // La fine si misura sull'ultima carta: l'aura dell'ultima allarga l'area scorrevole di
    // qualche pixel, e con scrollWidth la freccia resterebbe accesa senza niente da mostrare
    const last = el.lastElementChild?.getBoundingClientRect()
    const box = el.getBoundingClientRect()
    setEdges({
      start: el.scrollLeft <= 2,
      end: !last || last.right <= box.right + 2,
    })
  }, [])

  useEffect(() => {
    const el = scroller.current
    if (!el) return
    update()
    const observer = new ResizeObserver(update)
    observer.observe(el)

    // Trascinare con il mouse (il dito scorre già da solo; la tastiera usa le frecce). Lo
    // scorrimento è libero: la fila si ferma dove la lasci, e se la lanci prosegue un poco e
    // rallenta (niente coda con "riduci movimento"). Il clic che segue il rilascio non apre la
    // carta sotto il puntatore.
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    let drag: { x: number; left: number; moved: boolean; t: number; v: number } | null = null
    let glide = 0
    const stopGlide = () => cancelAnimationFrame(glide)
    const down = (e: PointerEvent) => {
      if (e.pointerType !== 'mouse' || e.button !== 0) return
      stopGlide()
      drag = { x: e.clientX, left: el.scrollLeft, moved: false, t: e.timeStamp, v: 0 }
    }
    const move = (e: PointerEvent) => {
      if (!drag) return
      const dx = e.clientX - drag.x
      if (!drag.moved && Math.abs(dx) < DRAG_THRESHOLD) return
      if (!drag.moved) {
        drag.moved = true
        el.setPointerCapture(e.pointerId)
      }
      const before = el.scrollLeft
      el.scrollLeft = drag.left - dx
      // Velocità in px/ms, smorzata: serve alla coda dopo il rilascio
      const dt = Math.max(1, e.timeStamp - drag.t)
      drag.v = 0.8 * ((el.scrollLeft - before) / dt) + 0.2 * drag.v
      drag.t = e.timeStamp
    }
    const up = (e: PointerEvent) => {
      // Fermo prima di rilasciare: nessuna coda, la fila resta dove l'hai lasciata
      if (drag && e.timeStamp - drag.t > 80) drag.v = 0
      if (drag?.moved) {
        el.addEventListener('click', (ev) => ev.stopPropagation(), { capture: true, once: true })
        let v = drag.v * 16 // px per fotogramma
        if (!reduced && Math.abs(v) > 1) {
          const step = () => {
            el.scrollLeft += v
            v *= 0.92
            if (Math.abs(v) > 0.5) glide = requestAnimationFrame(step)
          }
          glide = requestAnimationFrame(step)
        }
      }
      drag = null
    }
    // Le immagini delle carte non si trascinano come file: il trascinamento scorre la fila
    const noNativeDrag = (e: DragEvent) => e.preventDefault()
    el.addEventListener('pointerdown', down)
    el.addEventListener('pointermove', move)
    el.addEventListener('pointerup', up)
    el.addEventListener('pointercancel', up)
    el.addEventListener('dragstart', noNativeDrag)
    el.addEventListener('scroll', update, { passive: true })
    return () => {
      observer.disconnect()
      el.removeEventListener('pointerdown', down)
      el.removeEventListener('pointermove', move)
      el.removeEventListener('pointerup', up)
      el.removeEventListener('pointercancel', up)
      el.removeEventListener('dragstart', noNativeDrag)
      el.removeEventListener('scroll', update)
      stopGlide()
    }
  }, [update])

  // Una pagina alla volta, allineata a una carta: senza scatto, la meta si calcola sul passo
  // tra due carte (larghezza + spazio), così la pagina dopo parte sempre con una carta intera
  const page = (direction: 1 | -1) => {
    const el = scroller.current
    const [first, second] = el ? [...el.children] : []
    if (!el || !(first instanceof HTMLElement) || !(second instanceof HTMLElement)) return
    const pitch = second.offsetLeft - first.offsetLeft
    const perPage = Math.max(1, Math.floor((el.clientWidth + 1) / pitch))
    const target = (Math.round(el.scrollLeft / pitch) + direction * perPage) * pitch
    el.scrollTo({ left: Math.max(0, target), behavior: 'smooth' })
  }

  // Con il dito le frecce non servono (si trascina, e la carta che sporge dice che c'è altro):
  // coprirebbero proprio quella carta
  const arrow = (direction: 1 | -1) => {
    const disabled = direction === -1 ? edges.start : edges.end
    return (
      <button
        type="button"
        onClick={() => page(direction)}
        disabled={disabled}
        aria-label={`${direction === -1 ? 'Carte precedenti' : 'Carte successive'} di ${label}`}
        className={`absolute top-1/2 z-10 -translate-y-1/2 cursor-pointer rounded-full border-0 bg-transparent p-0 transition-opacity disabled:pointer-events-none disabled:opacity-0 pointer-coarse:hidden ${
          direction === -1 ? '-left-2 xl:-left-4' : '-right-2 xl:-right-4'
        }`}
      >
        <Medallion size={44}>
          <Icon
            name={direction === -1 ? 'indietro' : 'avanti'}
            size={18}
            className="text-gold-bright"
          />
        </Medallion>
      </button>
    )
  }

  return (
    <div className="relative">
      {arrow(-1)}
      <ul
        ref={scroller}
        className="grid [scrollbar-width:none] auto-cols-[calc((100%-3*0.625rem)/3.3)] grid-flow-col gap-x-2.5 overflow-x-auto overflow-y-hidden overscroll-x-contain pt-5 pb-4 sm:auto-cols-[calc((100%-3*0.75rem)/4)] sm:gap-x-3 xl:auto-cols-[calc((100%-5*1.25rem)/6)] xl:gap-x-5 pointer-coarse:snap-x pointer-coarse:snap-mandatory [&::-webkit-scrollbar]:hidden pointer-coarse:[&>li]:snap-start"
      >
        {children}
      </ul>
      {arrow(1)}
    </div>
  )
}
