import { useState } from 'react'
import { useNavigate, useParams, useSearchParams } from 'react-router'
import { PATHS, backofficeCardPath } from '@/app/paths'
import { cardArtUrl, cardCodeFromImage } from '@/components/game/cardArt'
import { GameCard } from '@/components/game/GameCard'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { FormAlert } from '@/components/ui/FormAlert'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { SelectField } from '@/components/ui/SelectField'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import { TextField } from '@/components/ui/TextField'
import type { CardType } from '@/domain/game'
import { ELEMENT_LABELS, TIER_LABELS, cardName } from '@/domain/labels'
import { PLANET_TIER, SIGN_ELEMENT, toPlanetCode, toSignCode } from '@/domain/rules'
import type {
  BackofficeCard,
  BackofficeCardInput,
  BackofficeCatalog,
} from '@/features/backoffice/api'
import {
  AdminHeader,
  AsideTitle,
  DangerAction,
  DangerZone,
  EditPage,
  FormSection,
  LockedField,
  SaveBar,
  StatusBadge,
} from '@/features/backoffice/components/AdminLayout'
import { useUnsavedChanges } from '@/features/backoffice/components/unsavedGuardContext'
import { BACKOFFICE_COPY, cardErrorMessage } from '@/features/backoffice/messages'
import { useBackofficeCardActions, useBackofficeCards } from '@/features/backoffice/queries'
import type { CardDefinition } from '@/features/cards/types'
import { StatPills } from '@/features/decks/components/StatPills'

const COPY = BACKOFFICE_COPY.card

/** Le Case che il gioco ha oggi (il backend ne accetta solo una). */
const HOUSES = [{ value: 'I', label: COPY.houseOne }]

/** Il modulo: gli id come testo, come li vogliono i selettori. */
interface Form {
  signId: string
  planetId: string
  house: string
  number: string
  imgId: string
}

const formOf = (entry: BackofficeCard | null): Form => ({
  signId: entry ? String(entry.signId) : '',
  planetId: entry?.planetId != null ? String(entry.planetId) : '',
  house: entry?.card.house ?? 'I',
  number: entry?.number ?? '',
  imgId: entry?.imgId ?? '',
})

/**
 * La carta come la vedrà il gioco, dai valori del modulo: nome, rarità ed elemento seguono il
 * pianeta e il segno; i valori di segno e pianeta sono quelli del backend (li prende da una carta
 * con lo stesso segno e da una con lo stesso pianeta).
 */
function previewCard(
  form: Form,
  type: CardType,
  catalog: BackofficeCatalog,
  id: number,
): CardDefinition | null {
  const signName = catalog.signs.find((s) => String(s.id) === form.signId)?.name
  const sign = signName ? toSignCode(signName) : null
  if (!sign) return null
  const planetName = catalog.planets.find((p) => String(p.id) === form.planetId)?.name
  const planet = type === 'CREATURE' && planetName ? toPlanetCode(planetName) : null
  if (type === 'CREATURE' && !planet) return null
  const withSign = catalog.cards.find((c) => c.card.sign === sign)?.card
  const withPlanet = planet ? catalog.cards.find((c) => c.card.planet === planet)?.card : null
  const code = cardCodeFromImage(form.imgId.trim())
  return {
    id,
    code,
    type,
    name: cardName(planet, sign),
    sign,
    element: SIGN_ELEMENT[sign],
    planet,
    tier: planet ? PLANET_TIER[planet] : 'ASCENDANT',
    house: type === 'CREATURE' ? form.house : null,
    signStats: withSign?.signStats ?? { atk: 0, def: 0 },
    planetStats: withPlanet?.planetStats ?? null,
    imageUrl: code ? cardArtUrl(code) : null,
  }
}

/**
 * Backoffice · Carta (S12): modifica o creazione di una Creatura o di un Ascendente, sullo schema
 * comune delle pagine di modifica. Sezioni: Identità (pianeta, segno, Casa; rarità ed elemento ne
 * derivano e sono bloccati), Stampa (numero, file dell'illustrazione), Valori (li calcola il server).
 * A destra l'anteprima come nel gioco; in fondo la barra Salva e la zona pericolosa (togli dal
 * catalogo, con conferma / rimetti).
 *
 * Della tavola mancano, perché il backend non li ha: la citazione, il caricamento dell'immagine e
 * il confronto «valori stampati / regole».
 */
export function BackofficeCardPage() {
  const { cardId } = useParams()
  const [params] = useSearchParams()
  const catalog = useBackofficeCards()
  const isNew = cardId === undefined
  const entry = isNew ? null : (catalog.cards.find((c) => String(c.id) === cardId) ?? null)

  if (!isNew && !entry)
    return (
      <EditPage
        title={COPY.notFound}
        header={
          <AdminHeader
            crumbs={[{ label: COPY.catalog, to: PATHS.backoffice }]}
            title={COPY.notFound}
          />
        }
      >
        {null}
      </EditPage>
    )

  const type: CardType =
    entry?.card.type ?? (params.get('tipo') === 'ASCENDANT' ? 'ASCENDANT' : 'CREATURE')
  // La chiave rimette il modulo com'era quando cambia la carta (o dopo una creazione)
  return <CardEditor key={entry?.id ?? 'nuova'} entry={entry} type={type} catalog={catalog} />
}

function CardEditor({
  entry,
  type,
  catalog,
}: {
  entry: BackofficeCard | null
  type: CardType
  catalog: BackofficeCatalog
}) {
  const navigate = useNavigate()
  const toast = useToast()
  const { save, deactivate, restore } = useBackofficeCardActions()
  const initial = formOf(entry)
  const [form, setForm] = useState<Form>(initial)
  const [confirming, setConfirming] = useState(false)
  const creature = type === 'CREATURE'
  const set = (patch: Partial<Form>) => {
    setForm((f) => ({ ...f, ...patch }))
    save.reset()
  }

  const preview = previewCard(form, type, catalog, entry?.id ?? 0)
  const dirty = entry === null || JSON.stringify(form) !== JSON.stringify(initial)
  const changed = JSON.stringify(form) !== JSON.stringify(initial)
  const go = useUnsavedChanges(changed)
  // Cosa manca per salvare; l'errore del server non spegne Salva (si può riprovare)
  const missing =
    form.signId === '' || (creature && form.planetId === '')
      ? creature
        ? COPY.missingIdentity
        : COPY.missingSign
      : form.number.trim() === '' || form.imgId.trim() === ''
        ? COPY.missingPrint
        : null
  const problem = missing ?? (save.isError ? cardErrorMessage(save.error) : null)
  const canSave = dirty && missing === null
  const imageMissing = form.imgId.trim() !== '' && preview !== null && preview.imageUrl === null
  const listPath = creature ? PATHS.backoffice : PATHS.backofficeAscendants
  const title = entry?.card.name ?? (creature ? COPY.newCreature : COPY.newAscendant)

  const submit = () => {
    if (!canSave) return
    const input: BackofficeCardInput = {
      type,
      house: creature ? form.house : null,
      signId: Number(form.signId),
      planetId: creature ? Number(form.planetId) : null,
      imgId: form.imgId.trim(),
      number: form.number.trim(),
    }
    save.mutate(
      { id: entry?.id ?? null, input },
      {
        onSuccess: (saved) => {
          // Il modulo riparte da quello che il server ha salvato (numero e file ripuliti)
          setForm(formOf(saved))
          toast({
            tone: 'success',
            title: entry ? COPY.saved : COPY.created,
            text: saved.card.name,
          })
          if (!entry) navigate(backofficeCardPath(saved.id), { replace: true })
        },
      },
    )
  }

  const toggleActive = () => {
    if (!entry) return
    const action = entry.active ? deactivate : restore
    action.mutate(entry.id, {
      onSuccess: () => {
        setConfirming(false)
        toast({ tone: 'success', title: entry.active ? COPY.deactivated : COPY.restored })
      },
    })
  }
  const stateError = deactivate.error ?? restore.error

  const signOptions = catalog.signs.map((s) => ({ value: String(s.id), label: s.name }))
  const planetOptions = catalog.planets.map((p) => ({ value: String(p.id), label: p.name }))

  return (
    <EditPage
      title={title}
      header={
        <AdminHeader
          crumbs={[
            { label: creature ? COPY.catalog : COPY.ascendants, to: listPath },
            { label: entry ? `${entry.number} ${entry.card.name}` : title },
          ]}
          title={title}
          meta={
            entry &&
            (entry.active ? (
              <StatusBadge tone="success">{BACKOFFICE_COPY.catalog.active}</StatusBadge>
            ) : (
              <StatusBadge tone="muted">{BACKOFFICE_COPY.catalog.inactive}</StatusBadge>
            ))
          }
          description={
            entry
              ? [TIER_LABELS[entry.card.tier], entry.card.house && `Casa ${entry.card.house}`]
                  .filter(Boolean)
                  .join(' · ')
              : creature
                ? COPY.newCreatureText
                : COPY.newAscendantText
          }
        />
      }
      aside={
        <>
          <AsideTitle>{COPY.preview}</AsideTitle>
          <div className="flex justify-center">
            <GameCard
              size="l"
              imageUrl={preview?.imageUrl ?? null}
              label={preview?.name ?? title}
              aura={preview && preview.imageUrl ? preview.tier : undefined}
              dimmed={entry !== null && !entry.active}
            />
          </div>
          <div className="flex items-center justify-center gap-4">
            <GameCard
              size="xs"
              imageUrl={preview?.imageUrl ?? null}
              label={preview?.name ?? title}
            />
            <span className="max-w-40 text-text-muted type-caption">{COPY.previewSmall}</span>
          </div>
        </>
      }
    >
      <FormSection title={COPY.identity} description={COPY.identityText}>
        <div className="grid gap-x-6 gap-y-5 md:grid-cols-2">
          {creature ? (
            <SelectField
              label={COPY.planet}
              placeholder={COPY.choose}
              options={planetOptions}
              value={form.planetId}
              onValueChange={(planetId) => set({ planetId })}
            />
          ) : (
            <LockedField
              label={COPY.type}
              value={COPY.ascendantType}
              hint={COPY.ascendantTypeHint}
            />
          )}
          <LockedField
            label={COPY.tier}
            value={preview ? TIER_LABELS[preview.tier] : '—'}
            hint={creature ? COPY.tierHint : COPY.ascendantTierHint}
          />
          <SelectField
            label={COPY.sign}
            placeholder={COPY.choose}
            options={signOptions}
            value={form.signId}
            onValueChange={(signId) => set({ signId })}
          />
          <LockedField
            label={COPY.element}
            value={preview ? ELEMENT_LABELS[preview.element] : '—'}
            hint={COPY.elementHint}
          />
          {creature && (
            <SelectField
              label={COPY.house}
              placeholder={COPY.choose}
              options={HOUSES}
              value={form.house}
              onValueChange={(house) => set({ house })}
            />
          )}
        </div>
      </FormSection>

      <FormSection title={COPY.print} description={COPY.printText}>
        <div className="grid gap-x-6 gap-y-5 md:grid-cols-[10rem_minmax(0,1fr)]">
          <TextField
            label={COPY.number}
            value={form.number}
            maxLength={10}
            onChange={(e) => set({ number: e.target.value })}
            hint={COPY.numberHint}
          />
          <TextField
            label={COPY.image}
            value={form.imgId}
            onChange={(e) => set({ imgId: e.target.value })}
            hint={imageMissing ? COPY.imageMissing : COPY.imageHint}
            spellCheck={false}
          />
        </div>
      </FormSection>

      {creature && (
        <FormSection title={COPY.stats} description={COPY.statsHint}>
          {preview ? (
            <StatPills card={preview} />
          ) : (
            <span className="text-text-muted type-meta">—</span>
          )}
        </FormSection>
      )}

      {entry && (
        <DangerZone>
          {stateError && !confirming && <FormAlert>{cardErrorMessage(stateError)}</FormAlert>}
          {entry.active ? (
            <DangerAction
              title={COPY.deactivate}
              text={COPY.deactivateText}
              action={
                <TertiaryButton
                  tone="risk"
                  icon="elimina"
                  onClick={() => {
                    deactivate.reset()
                    setConfirming(true)
                  }}
                >
                  {COPY.deactivate}
                </TertiaryButton>
              }
            />
          ) : (
            <DangerAction
              title={COPY.restore}
              text={COPY.inactiveNote}
              action={
                <TertiaryButton icon="ricicla" onClick={toggleActive} disabled={restore.isPending}>
                  {COPY.restore}
                </TertiaryButton>
              }
            />
          )}
        </DangerZone>
      )}

      <SaveBar
        visible={dirty}
        isNew={entry === null}
        problem={problem}
        saving={save.isPending}
        canSave={canSave}
        saveLabel={entry ? COPY.save : COPY.create}
        onSave={submit}
        onCancel={() => (entry ? setForm(initial) : go(listPath))}
      />

      {confirming && entry && (
        <Dialog
          label={COPY.deactivate}
          onClose={() => setConfirming(false)}
          className="max-w-[30rem]"
        >
          <div className="flex flex-col gap-4 px-6 pt-8 pb-6 md:px-8">
            <h2 className="pr-12 type-h2-m text-text md:type-h2">
              {COPY.deactivate}: {entry.card.name}
            </h2>
            <p className="text-text-soft type-body">{COPY.deactivateText}</p>
            {deactivate.isError && <FormAlert>{cardErrorMessage(deactivate.error)}</FormAlert>}
            <div className="flex flex-wrap items-center justify-end gap-3">
              <SecondaryButton onClick={() => setConfirming(false)} className="w-36">
                {COPY.cancel}
              </SecondaryButton>
              <TertiaryButton
                tone="risk"
                icon="elimina"
                disabled={deactivate.isPending}
                onClick={toggleActive}
              >
                {COPY.deactivate}
              </TertiaryButton>
            </div>
          </div>
        </Dialog>
      )}
    </EditPage>
  )
}
