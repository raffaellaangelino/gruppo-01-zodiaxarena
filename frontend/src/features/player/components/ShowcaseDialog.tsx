import { useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { GameCard } from '@/components/game/GameCard'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import type { CardDefinition } from '@/features/cards/types'
import { collectionQuery } from '@/features/collection/queries'
import { PROFILE_COPY } from '@/features/player/messages'
import { SHOWCASE_MAX } from '@/features/player/profile'
import { myProfileQuery, useSaveShowcase } from '@/features/player/queries'
import { ApiError } from '@/lib/http'

const COPY = PROFILE_COPY.dialog

/** Proprietà di {@link ShowcaseDialog}. */
export interface ShowcaseDialogProps {
  /** Le carte che possiedi, nell'ordine in cui mostrarle (le più rare prima). */
  owned: CardDefinition[]
  /** La vetrina di adesso. */
  current: number[]
  onClose: () => void
}

/**
 * Scegliere la vetrina: le carte che possiedi in una griglia che scorre dentro la finestra; un
 * tocco sceglie o toglie, il numero sulla carta dice l'ordine. Fino a 6: a vetrina piena le
 * altre si spengono. "Salva" sostituisce tutta la vetrina (anche vuota).
 */
export function ShowcaseDialog({ owned, current, onClose }: ShowcaseDialogProps) {
  const toast = useToast()
  const queryClient = useQueryClient()
  const save = useSaveShowcase()
  const [chosen, setChosen] = useState<number[]>(() => current)
  const [failure, setFailure] = useState<'notOwned' | 'failed' | null>(null)
  const full = chosen.length >= SHOWCASE_MAX
  const unchanged = chosen.length === current.length && chosen.every((id, i) => id === current[i])

  const toggle = (id: number) => {
    setFailure(null)
    setChosen((list) =>
      list.includes(id)
        ? list.filter((x) => x !== id)
        : list.length < SHOWCASE_MAX
          ? [...list, id]
          : list,
    )
  }

  const submit = () => {
    setFailure(null)
    save.mutate(chosen, {
      onSuccess: () => {
        toast({ tone: 'success', title: COPY.saved })
        onClose()
      },
      onError: (error) => {
        if (error instanceof ApiError && error.code === 'CARD_NOT_OWNED') {
          // Una carta è uscita dalla collezione nel frattempo: si riallinea tutto e si toglie
          const missing = new Set((error.fieldErrors.rules ?? []).map(Number))
          setChosen((list) => list.filter((id) => !missing.has(id)))
          void queryClient.invalidateQueries({ queryKey: collectionQuery.queryKey })
          void queryClient.invalidateQueries({ queryKey: myProfileQuery.queryKey })
          setFailure('notOwned')
        } else setFailure('failed')
      },
    })
  }

  return (
    <Dialog label={COPY.title} onClose={onClose} className="max-w-[60rem]">
      <div className="flex max-h-[calc(100dvh-4rem)] flex-col gap-4 px-6 pt-8 pb-6 md:px-8">
        <div className="flex flex-col gap-2">
          <h2 className="pr-12 type-h2-m text-text md:type-h2">{COPY.title}</h2>
          <p className="text-text-soft type-body">{COPY.text(SHOWCASE_MAX)}</p>
        </div>
        {failure && <FormAlert>{COPY[failure]}</FormAlert>}
        {/* Solo la griglia scorre: titolo e pulsanti restano fermi */}
        <ul className="-mx-2 grid min-h-0 flex-1 grid-cols-3 gap-3 overflow-y-auto overscroll-contain p-2 sm:grid-cols-5 lg:grid-cols-6">
          {owned.map((card) => {
            const order = chosen.indexOf(card.id)
            const selected = order >= 0
            return (
              <li key={card.id} className="relative">
                <GameCard
                  size="fluid"
                  imageUrl={card.imageUrl}
                  label={selected ? `${card.name}, in vetrina al posto ${order + 1}` : card.name}
                  aura={card.tier}
                  selected={selected}
                  dimmed={full && !selected}
                  onSelect={() => toggle(card.id)}
                />
                {selected && (
                  <span
                    aria-hidden="true"
                    className="pointer-events-none absolute -top-2 -right-2 z-10 flex size-7 items-center justify-center rounded-full bg-(image:--za-btn-gold) font-display text-[0.9375rem] font-bold text-bg shadow-[0_2px_6px_rgba(0,0,0,0.5)]"
                  >
                    {order + 1}
                  </span>
                )}
              </li>
            )
          })}
        </ul>
        <div className="flex flex-wrap items-center gap-3">
          <p aria-live="polite" className="text-text-muted type-meta">
            {COPY.count(chosen.length, SHOWCASE_MAX)}
            {full && <span className="block">{COPY.full}</span>}
          </p>
          {chosen.length > 0 && (
            <TertiaryButton icon="chiudi" onClick={() => setChosen([])}>
              {COPY.clear}
            </TertiaryButton>
          )}
          <span className="ml-auto flex flex-wrap gap-3">
            <SecondaryButton type="button" onClick={onClose} className="w-36">
              {COPY.cancel}
            </SecondaryButton>
            <GoldButton
              onClick={submit}
              disabled={unchanged}
              busy={save.isPending}
              className="w-44"
            >
              {COPY.save}
            </GoldButton>
          </span>
        </div>
      </div>
    </Dialog>
  )
}
