import { useId, useState, type FormEvent } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { GameCard } from '@/components/game/GameCard'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { FieldMessage } from '@/components/ui/FieldMessage'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { SelectField, type SelectOption } from '@/components/ui/SelectField'
import { TextField } from '@/components/ui/TextField'
import type { SignCode } from '@/domain/game'
import { SIGN_LABELS } from '@/domain/labels'
import { useCatalog } from '@/features/cards/queries'
import { NATAL_COPY as COPY } from '@/features/missions/messages'
import {
  previewNatalDeck,
  setupNatalDeck,
  type NatalBirthData,
  type NatalDeck,
} from '@/features/missions/natal'
import { natalCardName } from '@/features/missions/natalNames'
import { MISSIONS_KEY, NATAL_KEY } from '@/features/missions/queries'
import { playerSummaryQuery, usePlayerSummary } from '@/features/player/queries'
import { BirthDateFields } from '@/features/registration/components/BirthDateFields'
import type { BirthDateValues } from '@/features/registration/types'
import { toBirthDate } from '@/features/registration/validation'
import { ApiError } from '@/lib/http'

const SIGN_OPTIONS: SelectOption[] = (Object.keys(SIGN_LABELS) as SignCode[]).map((sign) => ({
  value: sign,
  label: SIGN_LABELS[sign],
}))

/** Errore di rete o del server, sopra i campi. */
type Failure = 'network' | 'server'

const failureOf = (error: unknown): Failure =>
  error instanceof ApiError && error.isNetworkError ? 'network' : 'server'

/** Le 8 carte dell'anteprima, con il nome sotto: quelle che non hai sono spente. */
function PreviewCards({ deck }: { deck: NatalDeck }) {
  const { byId } = useCatalog()
  return (
    <ul className="grid grid-cols-4 gap-x-3 gap-y-4">
      {deck.cards.map((card) => (
        <li
          key={`${card.planet ?? 'ASC'}-${card.sign}`}
          className="flex flex-col items-center gap-2"
        >
          <GameCard
            size="fluid"
            imageUrl={card.cardId ? (byId.get(card.cardId)?.imageUrl ?? null) : null}
            label={natalCardName(card)}
            missing={!card.owned}
          />
          <span className="text-center text-text-soft type-caption">{natalCardName(card)}</span>
        </li>
      ))}
    </ul>
  )
}

/**
 * Finestra del mazzo natale, in due passi. Prima i dati di nascita (data con i selettori
 * dell'iscrizione, ora facoltativa, Ascendente dichiarato) → anteprima delle 8 carte senza
 * salvare niente; poi la conferma, che è definitiva (il backend non permette di rifarlo). La data
 * deve dare il Sole dell'iscrizione: se no l'errore è sotto la data.
 */
export function NatalDeckDialog({ onClose }: { onClose: () => void }) {
  const queryClient = useQueryClient()
  const toast = useToast()
  const summary = usePlayerSummary()
  const ascendantMessageId = useId()
  const sun = SIGN_LABELS[summary.sign]

  const [date, setDate] = useState<BirthDateValues>({ day: '', month: '', year: '' })
  const [time, setTime] = useState('')
  const [ascendant, setAscendant] = useState<SignCode | ''>('')
  const [touched, setTouched] = useState(false)
  const [mismatch, setMismatch] = useState(false)
  const [failure, setFailure] = useState<Failure | null>(null)
  const [busy, setBusy] = useState(false)
  const [preview, setPreview] = useState<{ deck: NatalDeck; data: NatalBirthData } | null>(null)

  const parsed = toBirthDate(date)
  const dateError = mismatch
    ? COPY.dateMismatch(sun)
    : touched && 'problem' in parsed
      ? parsed.problem === 'future'
        ? COPY.dateFuture
        : COPY.dateIncomplete
      : undefined
  const ascendantError = touched && !ascendant ? COPY.ascendantMissing : undefined

  const data: NatalBirthData | null =
    'date' in parsed && ascendant
      ? { birthDate: parsed.date, birthTime: time || null, ascendant }
      : null

  const handleError = (error: unknown) => {
    if (error instanceof ApiError && error.code === 'BIRTH_DATE_MISMATCH') {
      setPreview(null)
      setMismatch(true)
    } else if (error instanceof ApiError && error.code === 'NATAL_CHART_ALREADY_SET') {
      void queryClient.invalidateQueries({ queryKey: NATAL_KEY })
      toast({ tone: 'info', title: COPY.alreadySet })
      onClose()
    } else setFailure(failureOf(error))
  }

  const showPreview = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setTouched(true)
    if (!data || busy) return
    setBusy(true)
    setFailure(null)
    try {
      setPreview({ deck: await previewNatalDeck(data), data })
    } catch (error) {
      handleError(error)
    } finally {
      setBusy(false)
    }
  }

  const confirm = async () => {
    if (!preview || busy) return
    setBusy(true)
    setFailure(null)
    try {
      const deck = await setupNatalDeck(preview.data)
      queryClient.setQueryData(NATAL_KEY, deck)
      if (deck.completed) {
        // Il premio è arrivato subito: saldo, missioni e Home
        void queryClient.invalidateQueries({ queryKey: playerSummaryQuery.queryKey })
        void queryClient.invalidateQueries({ queryKey: MISSIONS_KEY })
        toast({ tone: 'success', title: COPY.doneComplete(deck.reward) })
      } else toast({ tone: 'success', title: COPY.done, text: COPY.doneText })
      onClose()
    } catch (error) {
      handleError(error)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog sheet label={COPY.dialogTitle} onClose={onClose} className="max-w-[36rem]">
      {preview ? (
        <div className="flex flex-col gap-5 px-6 pt-8 pb-6 md:px-8">
          <div className="flex flex-col gap-2">
            <h2 className="pr-12 type-h2-m text-text md:type-h2">{COPY.dialogTitle}</h2>
            <p className="text-text-soft type-body">
              {COPY.previewOwned(
                preview.deck.progress?.done ?? preview.deck.cards.filter((c) => c.owned).length,
                preview.deck.cards.length,
                preview.deck.reward,
              )}
            </p>
          </div>
          {failure && <FormAlert>{COPY[failure]}</FormAlert>}
          <PreviewCards deck={preview.deck} />
          <p className="border-t border-line-soft pt-4 text-text-muted type-meta">{COPY.final}</p>
          <div className="flex flex-wrap items-center justify-end gap-3 max-sm:flex-nowrap max-sm:[&>*]:min-w-0 max-sm:[&>*]:flex-1">
            <SecondaryButton onClick={() => setPreview(null)} disabled={busy} className="w-36">
              {COPY.back}
            </SecondaryButton>
            <GoldButton onClick={() => void confirm()} busy={busy} className="w-44">
              {COPY.confirm}
            </GoldButton>
          </div>
        </div>
      ) : (
        <form
          noValidate
          onSubmit={(event) => void showPreview(event)}
          className="flex flex-col gap-5 px-6 pt-8 pb-6 md:px-8"
        >
          <div className="flex flex-col gap-2">
            <h2 className="pr-12 type-h2-m text-text md:type-h2">{COPY.dialogTitle}</h2>
            <p className="text-text-soft type-body">{COPY.dialogText}</p>
          </div>
          {failure && <FormAlert>{COPY[failure]}</FormAlert>}
          <BirthDateFields
            value={date}
            onChange={(part, value) => {
              setDate((d) => ({ ...d, [part]: value }))
              setMismatch(false)
            }}
            error={dateError}
            hint={COPY.dateHint(sun)}
          />
          <TextField
            type="time"
            label={COPY.time}
            value={time}
            onChange={(event) => setTime(event.target.value)}
            hint={COPY.timeHint}
          />
          <div className="flex flex-col gap-2">
            <SelectField
              label={COPY.ascendant}
              placeholder={COPY.ascendantPlaceholder}
              options={SIGN_OPTIONS}
              value={ascendant}
              invalid={!!ascendantError}
              onValueChange={(value) => setAscendant(value as SignCode)}
            />
            <FieldMessage id={ascendantMessageId} tone={ascendantError ? 'error' : 'neutral'}>
              {ascendantError ?? COPY.ascendantHint}
            </FieldMessage>
          </div>
          <div className="flex flex-wrap items-center justify-end gap-3 max-sm:flex-nowrap max-sm:[&>*]:min-w-0 max-sm:[&>*]:flex-1">
            <SecondaryButton onClick={onClose} className="w-36">
              {COPY.cancel}
            </SecondaryButton>
            <GoldButton type="submit" busy={busy} className="w-44">
              {COPY.seeCards}
            </GoldButton>
          </div>
        </form>
      )}
    </Dialog>
  )
}
