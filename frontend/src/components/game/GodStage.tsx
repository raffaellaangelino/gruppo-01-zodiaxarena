import { ElementEmblem } from '@/components/game/ElementEmblem'
import type { Element } from '@/domain/game'

/** Colore dell'elemento: solo per la luce dietro la figura. */
const ELEMENT_LIGHT: Record<Element, string> = {
  FIRE: 'var(--za-el-fuoco)',
  WATER: 'var(--za-el-acqua)',
  EARTH: 'var(--za-el-terra)',
  AIR: 'var(--za-el-aria)',
}

/** Proprietà di {@link GodStage}. */
export interface GodStageProps {
  /** La figura del Dio, ritagliata. */
  figure: string
  element: Element
  name: string
  /** Il titolo sotto il nome ("Signore della Fucina · Fuoco"). */
  epithet: string
}

/**
 * Il Dio in scena (landing di Giordano): la figura davanti al cerchio d'oro, nella luce del suo
 * elemento, poi l'emblema dell'elemento, il nome e il titolo. Niente riquadro né accenti colorati:
 * l'elemento lo dicono la luce e l'emblema, il nome è avorio come i titoli del gioco. Diverso da
 * `GodPanel` di proposito: qui il Dio si presenta come un personaggio, là si sceglie la Fazione
 * con il suo potere. Al passaggio la figura si alza appena.
 */
export function GodStage({ figure, element, name, epithet }: GodStageProps) {
  const light = ELEMENT_LIGHT[element]
  return (
    <div className="group flex flex-col items-center text-center">
      <div
        aria-hidden="true"
        className="relative flex h-75 w-full items-end justify-center max-sm:h-44"
      >
        <span
          className="absolute bottom-2.5 left-1/2 size-62.5 -translate-x-1/2 rounded-full max-sm:size-40"
          style={{
            background: `radial-gradient(circle, color-mix(in srgb, ${light} 42%, transparent) 0%, color-mix(in srgb, ${light} 12%, transparent) 46%, transparent 70%)`,
          }}
        />
        <span className="absolute bottom-8.5 left-1/2 size-50 -translate-x-1/2 rounded-full border border-gold/45 max-sm:size-32" />
        <img
          src={figure}
          loading="lazy"
          decoding="async"
          alt=""
          className="relative block h-72.5 w-auto max-w-[112%] object-contain transition-transform duration-(--za-dur-base) ease-(--za-ease-out) group-hover:-translate-y-1 motion-reduce:transition-none max-sm:h-42"
        />
      </div>
      <span className="relative -mt-7 max-sm:-mt-5.5">
        <ElementEmblem element={element} size={56} />
      </span>
      <h3 className="mt-2 font-display text-[1.375rem] font-bold tracking-[0.1em] text-text uppercase max-sm:text-[1.125rem]">
        {name}
      </h3>
      <span className="type-eyebrow tracking-[0.14em] text-gold uppercase max-sm:text-[0.6875rem]">
        {epithet}
      </span>
    </div>
  )
}
