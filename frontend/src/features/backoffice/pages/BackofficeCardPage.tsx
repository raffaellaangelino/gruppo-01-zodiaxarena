import { useState, type ReactNode } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router'
import { PATHS, backofficeCardPath } from '@/app/paths'
import { cardArtUrl, cardCodeFromImage } from '@/components/game/cardArt'
import { GameCard } from '@/components/game/GameCard'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { TilePanel } from '@/components/panels/TilePanel'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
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

/** Un campo che si ricava da altri: si legge, non si scrive. */
function Derived({ label, value, hint }: { label: string; value: string; hint: string }) {
  return (
    <div className="flex flex-col gap-2">
      <span className="text-text-soft type-meta-strong">{label}</span>
      <span className="flex h-11 items-center justify-between rounded-control bg-field-bg/50 px-4 text-text-soft inset-ring inset-ring-text/15 type-body">
        {value}
        <Icon name="bloccato" size={16} className="text-text-muted" />
      </span>
      <span className="text-text-muted type-caption">{hint}</span>
    </div>
  )
}

/**
 * Backoffice · Carta (S12, tavola Backoffice-Carta): modifica o creazione di una Creatura o di un
 * Ascendente. Si scelgono pianeta (solo Creature), segno e Casa; rarità ed elemento ne derivano
 * (V7) e sono bloccati; numero e file dell'illustrazione si scrivono. I valori li calcola il server
 * (si vedono, non si scrivono). A destra l'anteprima come nel gioco. In testa Annulla e Salva con
 * «Modifiche non salvate»; in fondo «Togli dal catalogo» (con conferma) o «Rimetti».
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
      <Frame>
        <p className="mt-10 text-text-soft type-body">{COPY.notFound}</p>
        <Link to={PATHS.backoffice} className="mt-3 text-gold-bright type-meta-strong">
          {COPY.catalog} ›
        </Link>
      </Frame>
    )

  const type: CardType =
    entry?.card.type ?? (params.get('tipo') === 'ASCENDANT' ? 'ASCENDANT' : 'CREATURE')
  // La chiave rimette il modulo com'era quando cambia la carta (o dopo una creazione)
  return <CardEditor key={entry?.id ?? 'nuova'} entry={entry} type={type} catalog={catalog} />
}

/** Il contenitore della pagina. */
function Frame({ children }: { children: ReactNode }) {
  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-5 pb-10 md:pt-[calc(var(--shell-top)+1.25rem)] xl:px-8">
      {children}
    </main>
  )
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
  const dirty = JSON.stringify(form) !== JSON.stringify(initial)
  const complete =
    form.signId !== '' &&
    (!creature || form.planetId !== '') &&
    form.number.trim() !== '' &&
    form.imgId.trim() !== ''
  const imageMissing = form.imgId.trim() !== '' && preview !== null && preview.imageUrl === null
  const listPath = creature ? PATHS.backoffice : PATHS.backofficeAscendants
  const title = preview?.name ?? (creature ? COPY.newCreature : COPY.newAscendant)

  const submit = () => {
    if (!complete) return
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
    <Frame>
      <title>{`${title} · Backoffice · Zodiax Arena`}</title>
      <nav aria-label="Percorso" className="flex items-center gap-2 type-meta">
        <Link
          to={listPath}
          className="text-gold-bright no-underline type-meta-strong hover:underline"
        >
          {creature ? COPY.catalog : COPY.ascendants}
        </Link>
        <Icon name="avanti" size={14} className="text-text-muted" />
        <span className="text-text-soft">
          {entry
            ? `${entry.number} ${entry.card.name}`
            : creature
              ? COPY.newCreature
              : COPY.newAscendant}
        </span>
      </nav>

      <header className="mt-2 flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-text type-h1-m xl:type-h1">{title}</h1>
          {preview && (
            <p className="mt-1 text-text-soft type-meta">
              {TIER_LABELS[preview.tier]}
              {preview.house && ` · Casa ${preview.house}`}
              {entry && !entry.active && ` · ${BACKOFFICE_COPY.catalog.inactive}`}
            </p>
          )}
        </div>
        <div className="flex flex-wrap items-center gap-3">
          {dirty && <span className="text-text-soft type-meta">{COPY.unsaved}</span>}
          <SecondaryButton
            onClick={() => (entry ? setForm(initial) : navigate(listPath))}
            disabled={entry !== null && !dirty}
            className="w-36"
          >
            {COPY.cancel}
          </SecondaryButton>
          <GoldButton
            onClick={submit}
            disabled={!complete || (entry !== null && !dirty)}
            busy={save.isPending}
            className="w-36"
          >
            {COPY.save}
          </GoldButton>
        </div>
      </header>

      <div className="mt-6 grid items-start gap-8 xl:grid-cols-[minmax(0,1fr)_22rem]">
        <TilePanel>
          <div className="flex flex-col gap-6 px-6 py-6 md:px-7">
            {save.isError && <FormAlert>{cardErrorMessage(save.error)}</FormAlert>}
            {!complete && dirty && (
              <p className="text-text-muted type-meta">{COPY.required.missing}</p>
            )}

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
                <Derived label={COPY.type} value="Ascendente" hint="Senza pianeta e senza Casa" />
              )}
              <Derived
                label={COPY.tier}
                value={preview ? TIER_LABELS[preview.tier] : '—'}
                hint={creature ? COPY.tierHint : 'Gli Ascendenti hanno una rarità propria'}
              />
              <SelectField
                label={COPY.sign}
                placeholder={COPY.choose}
                options={signOptions}
                value={form.signId}
                onValueChange={(signId) => set({ signId })}
              />
              <Derived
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
              <TextField
                label={COPY.number}
                value={form.number}
                maxLength={10}
                onChange={(e) => set({ number: e.target.value })}
                hint={COPY.numberHint}
              />
            </div>

            <TextField
              label={COPY.image}
              value={form.imgId}
              onChange={(e) => set({ imgId: e.target.value })}
              hint={imageMissing ? COPY.imageMissing : COPY.imageHint}
              spellCheck={false}
            />

            {creature && preview && (
              <div className="flex flex-col gap-2 border-t border-line-soft pt-5">
                <span className="text-text-soft type-meta-strong">{COPY.stats}</span>
                <StatPills card={preview} />
                <span className="text-text-muted type-caption">{COPY.statsHint}</span>
              </div>
            )}

            {entry && (
              <div className="flex flex-col gap-3 border-t border-line-soft pt-5">
                {!entry.active && <p className="text-text-soft type-meta">{COPY.inactiveNote}</p>}
                {stateError && !confirming && <FormAlert>{cardErrorMessage(stateError)}</FormAlert>}
                <span>
                  {entry.active ? (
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
                  ) : (
                    <TertiaryButton
                      icon="ricicla"
                      onClick={toggleActive}
                      disabled={restore.isPending}
                    >
                      {COPY.restore}
                    </TertiaryButton>
                  )}
                </span>
              </div>
            )}
          </div>
        </TilePanel>

        <aside aria-label={COPY.preview} className="flex flex-col items-center gap-5">
          <span className="type-eyebrow tracking-[0.14em] text-gold uppercase">{COPY.preview}</span>
          <GameCard
            size="l"
            imageUrl={preview?.imageUrl ?? null}
            label={preview?.name ?? title}
            aura={preview && preview.imageUrl ? preview.tier : undefined}
            dimmed={entry !== null && !entry.active}
          />
          <div className="flex items-center gap-4">
            <GameCard
              size="xs"
              imageUrl={preview?.imageUrl ?? null}
              label={preview?.name ?? title}
            />
            <span className="max-w-40 text-text-muted type-caption">{COPY.previewSmall}</span>
          </div>
        </aside>
      </div>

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
    </Frame>
  )
}
