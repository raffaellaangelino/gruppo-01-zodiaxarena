import type { MissionProgress } from '@/features/missions/api'
import { MISSIONS_COPY as COPY } from '@/features/missions/messages'

/** Filo d'oro che si riempie, con il conto "6/10" (missioni e mazzo natale). */
export function ProgressLine({ title, progress }: { title: string; progress: MissionProgress }) {
  const { done, total } = progress
  return (
    <span className="flex min-w-0 items-center gap-3">
      <progress
        aria-label={COPY.progress(title, done, total)}
        value={Math.min(done, total)}
        max={total}
        className="h-1 min-w-0 flex-1 appearance-none overflow-hidden rounded-full bg-text-muted/25 [&::-moz-progress-bar]:bg-gold [&::-webkit-progress-bar]:bg-text-muted/25 [&::-webkit-progress-value]:rounded-full [&::-webkit-progress-value]:bg-gold"
      />
      <span aria-hidden="true" className="w-11 text-right text-text-soft tabular-nums type-meta">
        {Math.min(done, total)}/{total}
      </span>
    </span>
  )
}
