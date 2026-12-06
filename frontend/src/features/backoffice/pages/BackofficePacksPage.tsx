import { useState } from 'react'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { TilePanel } from '@/components/panels/TilePanel'
import { FormAlert } from '@/components/ui/FormAlert'
import { GoldButton } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { LineTitle } from '@/components/ui/LineTitle'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { SelectField } from '@/components/ui/SelectField'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import { TextField } from '@/components/ui/TextField'
import type { BackofficePack, BackofficePackInput } from '@/features/backoffice/api'
import { Stepper } from '@/features/backoffice/components/Stepper'
import { BACKOFFICE_COPY, packErrorMessage } from '@/features/backoffice/messages'
import { useBackofficePackActions, useBackofficePacks } from '@/features/backoffice/queries'
import { usePlayerSummary } from '@/features/player/queries'
import { PackPanel } from '@/features/shop/components/PackPanel'
import { SlotTokens } from '@/features/shop/components/SlotTokens'
import { SLOT_LABELS } from '@/features/shop/messages'
import type { ShopPack, SlotType, StarTier } from '@/features/shop/types'

const COPY = BACKOFFICE_COPY.packs

/** Tipi di slot nell'ordine dell'apertura (come nei pacchetti del backend). */
const SLOT_ORDER: SlotType[] = ['COMMON', 'RARE', 'EPIC', 'LEGENDARY', 'ASCENDANT', 'STAR']

/** Cosa può uscire dalla Stella, con il colore della rarità per la barra. */
const STAR_TIERS: { tier: StarTier; label: string; color: string }[] = [
  { tier: 'RARE', label: 'Rara', color: 'bg-tier-rara' },
  { tier: 'EPIC', label: 'Epica', color: 'bg-tier-epica' },
  { tier: 'LEGENDARY', label: 'Leggendaria', color: 'bg-tier-leggendaria' },
  { tier: 'ASCENDANT', label: 'Ascendente', color: 'bg-tier-ascendente' },
]

/** Il modulo: numeri e date come testo, come li tengono i campi. */
interface Form {
  code: string
  name: string
  role: string
  price: string
  purchaseLimit: BackofficePack['purchaseLimit']
  /** `AAAA-MM-GG` oppure vuoto (subito). */
  release: string
  sortOrder: string
  counts: Record<SlotType, number>
  /** Percentuali della Stella. */
  odds: Record<StarTier, string>
}

const pad = (n: number) => String(n).padStart(2, '0')
const toDateInput = (iso: string | null) => {
  if (!iso) return ''
  const d = new Date(iso)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}
/** Percentuale leggibile da una probabilità del backend (0.08 → "8"). */
const toPercent = (p: number) => String(+(p * 100).toFixed(2))

const EMPTY_COUNTS: Record<SlotType, number> = {
  COMMON: 0,
  RARE: 0,
  EPIC: 0,
  LEGENDARY: 0,
  ASCENDANT: 0,
  STAR: 0,
}

function formOf(pack: BackofficePack | null, nextOrder: number): Form {
  const counts = { ...EMPTY_COUNTS }
  pack?.slots.forEach((s) => (counts[s.slotType] += 1))
  const odds = { RARE: '0', EPIC: '0', LEGENDARY: '0', ASCENDANT: '0' }
  pack?.starOdds.forEach((o) => (odds[o.rarity] = toPercent(o.probability)))
  return {
    code: pack?.code ?? '',
    name: pack?.name ?? '',
    role: pack?.role ?? '',
    price: pack ? String(pack.price) : '',
    purchaseLimit: pack?.purchaseLimit ?? 'NONE',
    release: toDateInput(pack?.releasedAt ?? null),
    sortOrder: String(pack?.sortOrder ?? nextOrder),
    counts,
    odds,
  }
}

/** La struttura come lista di slot, nell'ordine dell'apertura. */
const slotsOf = (counts: Record<SlotType, number>): SlotType[] =>
  SLOT_ORDER.flatMap((type) => Array<SlotType>(counts[type]).fill(type))

/** Somma delle percentuali, arrotondata ai centesimi. */
const oddsSum = (odds: Record<StarTier, string>) =>
  +STAR_TIERS.reduce((sum, { tier }) => sum + (Number(odds[tier]) || 0), 0).toFixed(2)

/** Stato di un pacchetto per l'elenco. */
function stateOf(pack: BackofficePack, now: number): keyof typeof COPY.state {
  if (!pack.active) return 'retired'
  if (pack.releasedAt && Date.parse(pack.releasedAt) > now) return 'scheduled'
  return 'onSale'
}

const STATE_TONE = {
  onSale: 'text-success',
  scheduled: 'text-warning',
  retired: 'text-text-muted',
  draft: 'text-gold-bright',
} as const

/**
 * Backoffice · Pacchetti (S13, tavole Backoffice-Pacchetti e -Errore). A sinistra i pacchetti con
 * lo stato; al centro il modulo del pacchetto scelto: nome, codice, descrizione, prezzo, limite,
 * data di uscita e posizione, la struttura con i contatori per tipo di slot e le probabilità della
 * Stella con la barra e la somma (Salva resta spento finché non fa 100%); a destra l'anteprima con il
 * pannello vero del Negozio. In fondo Ritira, Rimetti, Elimina.
 *
 * Della tavola manca il campo «Set» (il backend non lo ha); il prezzo non ha vincoli oltre a
 * essere positivo. Con modifiche non salvate l'elenco è fermo: prima Salva o Annulla.
 */
export function BackofficePacksPage() {
  const packs = useBackofficePacks()
  const sorted = [...packs].sort((a, b) => a.sortOrder - b.sortOrder || a.id - b.id)
  const [selected, setSelected] = useState<number | 'new' | null>(null)
  const current =
    selected === 'new' ? null : (sorted.find((p) => p.id === selected) ?? sorted[0] ?? null)
  const isNew = selected === 'new' || current === null
  return (
    <PackEditor
      // Il modulo riparte da capo quando cambia il pacchetto (o dopo una creazione)
      key={isNew ? 'nuovo' : current.id}
      packs={sorted}
      pack={isNew ? null : current}
      onSelect={setSelected}
    />
  )
}

function PackEditor({
  packs,
  pack,
  onSelect,
}: {
  packs: BackofficePack[]
  pack: BackofficePack | null
  onSelect: (id: number | 'new') => void
}) {
  const toast = useToast()
  const { credits } = usePlayerSummary()
  const { save, retire, restore, remove } = useBackofficePackActions()
  const nextOrder = Math.max(0, ...packs.map((p) => p.sortOrder)) + 1
  const initial = formOf(pack, nextOrder)
  const [form, setForm] = useState<Form>(initial)
  const [confirm, setConfirm] = useState<'retire' | 'remove' | null>(null)
  // "Adesso" per lo stato dei pacchetti: fermo per tutta la vita del modulo
  const [now] = useState(() => Date.now())
  const set = (patch: Partial<Form>) => {
    setForm((f) => ({ ...f, ...patch }))
    save.reset()
  }

  const slots = slotsOf(form.counts)
  const hasStar = form.counts.STAR > 0
  const sum = oddsSum(form.odds)
  const sumOk = !hasStar || Math.abs(sum - 100) < 0.005
  const price = Number(form.price)
  const order = Number(form.sortOrder)
  const complete =
    form.name.trim() !== '' &&
    /^[A-Z0-9_]+$/.test(form.code.trim()) &&
    Number.isInteger(price) &&
    price > 0 &&
    Number.isInteger(order) &&
    order >= 0 &&
    slots.length > 0
  const dirty = pack === null || JSON.stringify(form) !== JSON.stringify(initial)
  const canSave = dirty && complete && sumOk

  const submit = () => {
    if (!canSave) return
    const input: BackofficePackInput = {
      code: form.code.trim(),
      name: form.name.trim(),
      role: form.role.trim() || null,
      price,
      purchaseLimit: form.purchaseLimit,
      // Data non toccata: si rimanda quella del backend, senza passare dal fuso orario
      releasedAt:
        form.release === initial.release
          ? (pack?.releasedAt ?? null)
          : form.release
            ? new Date(`${form.release}T00:00:00`).toISOString()
            : null,
      active: pack?.active ?? true,
      sortOrder: order,
      slots: slots.map((slotType, i) => ({ slotNumber: i + 1, slotType })),
      starOdds: hasStar
        ? STAR_TIERS.map(({ tier }) => ({
            rarity: tier,
            probability: Math.round((Number(form.odds[tier]) || 0) * 100) / 10000,
          }))
        : [],
    }
    save.mutate(
      { id: pack?.id ?? null, input },
      {
        onSuccess: (saved) => {
          setForm(formOf(saved, nextOrder))
          toast({ tone: 'success', title: pack ? COPY.saved : COPY.created, text: saved.name })
          if (!pack) onSelect(saved.id)
        },
      },
    )
  }

  const runConfirmed = () => {
    if (!pack || !confirm) return
    const action = confirm === 'retire' ? retire : remove
    action.mutate(pack.id, {
      onSuccess: () => {
        setConfirm(null)
        toast({ tone: 'success', title: confirm === 'retire' ? COPY.retired : COPY.removed })
        if (confirm === 'remove') {
          const other = packs.find((p) => p.id !== pack.id)
          if (other) onSelect(other.id)
        }
      },
    })
  }
  const stateError = retire.error ?? restore.error ?? remove.error

  const onSale = packs.filter((p) => stateOf(p, now) === 'onSale').length
  const scheduled = packs.filter((p) => stateOf(p, now) === 'scheduled').length

  const preview: ShopPack = {
    code: form.code.trim(),
    name: form.name.trim() || COPY.newName,
    role: form.role.trim(),
    price: price > 0 ? price : 0,
    cardCount: slots.length,
    slots,
    starOdds: { RARE: 0, EPIC: 0, LEGENDARY: 0, ASCENDANT: 0 },
    guarantees: [],
    limit: form.purchaseLimit === 'NONE' ? null : form.purchaseLimit,
    available: true,
    unavailableReason: null,
    availableAgainAt: null,
  }

  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-5 pb-6 md:pt-[calc(var(--shell-top)+1.5rem)] xl:h-dvh xl:px-8">
      <title>{`${COPY.title} · Backoffice · Zodiax Arena`}</title>
      <header className="flex shrink-0 flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-text type-h1-m xl:type-h1">{COPY.title}</h1>
          <p className="mt-1 text-text-soft type-meta">
            {COPY.summary(packs.length, onSale, scheduled)}
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-3">
          {dirty && (
            <span
              className={`type-meta ${complete && sumOk ? 'text-text-soft' : 'text-danger-soft'}`}
            >
              {complete && sumOk ? COPY.unsaved : COPY.fixToSave}
            </span>
          )}
          <SecondaryButton
            onClick={() => (pack ? setForm(initial) : onSelect(packs[0]?.id ?? 'new'))}
            disabled={pack !== null && !dirty}
            className="w-36"
          >
            {COPY.cancel}
          </SecondaryButton>
          <GoldButton onClick={submit} disabled={!canSave} busy={save.isPending} className="w-36">
            {COPY.save}
          </GoldButton>
        </div>
      </header>

      <div className="mt-6 grid gap-6 xl:min-h-0 xl:flex-1 xl:grid-cols-[17rem_minmax(0,1fr)_21rem]">
        {/* Elenco dei pacchetti */}
        <TilePanel
          aria-label={COPY.list}
          className="tile-panel--scroll flex flex-col self-start xl:max-h-full xl:min-h-0 [&>.tile-panel\_\_content]:flex [&>.tile-panel\_\_content]:min-h-0 [&>.tile-panel\_\_content]:flex-col"
        >
          <div className="flex min-h-0 flex-col px-4 pt-4 pb-3">
            <div className="flex shrink-0">
              <LineTitle stretch>{COPY.list}</LineTitle>
            </div>
            <ul className="mt-2 -mr-2 min-h-0 overflow-y-auto overscroll-contain pr-2">
              {packs.map((p) => {
                const state = stateOf(p, now)
                const active = pack?.id === p.id
                return (
                  <li key={p.id} className="relative border-t border-line-soft first:border-t-0">
                    <button
                      type="button"
                      onClick={() => onSelect(p.id)}
                      disabled={dirty && !active}
                      aria-current={active ? 'true' : undefined}
                      className={`flex w-full cursor-pointer items-center gap-3 border-0 px-2 py-3 text-left disabled:cursor-default disabled:opacity-50 ${active ? 'bg-surface-3/60' : 'bg-transparent hover:bg-surface-3/30'}`}
                    >
                      <span className="flex min-w-0 flex-1 flex-col">
                        <span className="truncate text-text type-body-strong">{p.name}</span>
                        <span className="text-text-muted type-caption">
                          {COPY.line(p.slots.length, p.price)}
                        </span>
                      </span>
                      <span className={`shrink-0 font-bold type-caption ${STATE_TONE[state]}`}>
                        {COPY.state[state]}
                      </span>
                    </button>
                  </li>
                )
              })}
              {pack === null && (
                <li className="relative border-t border-line-soft">
                  <span className="flex items-center gap-3 bg-surface-3/60 px-2 py-3">
                    <span className="flex-1 text-text type-body-strong">
                      {form.name.trim() || COPY.newName}
                    </span>
                    <span className={`font-bold type-caption ${STATE_TONE.draft}`}>
                      {COPY.state.draft}
                    </span>
                  </span>
                </li>
              )}
            </ul>
            <span className="mt-3 shrink-0">
              <TertiaryButton icon="aggiungi" onClick={() => onSelect('new')} disabled={dirty}>
                {COPY.newPack}
              </TertiaryButton>
            </span>
          </div>
        </TilePanel>

        {/* Il modulo: su desktop scorre dentro il pannello */}
        <TilePanel
          aria-label={form.name.trim() || COPY.newName}
          className="tile-panel--scroll flex flex-col xl:min-h-0 [&>.tile-panel\_\_content]:flex [&>.tile-panel\_\_content]:min-h-0 [&>.tile-panel\_\_content]:flex-col"
        >
          <div className="flex min-h-0 flex-col gap-6 overflow-y-auto overscroll-contain px-6 py-6">
            {save.isError && <FormAlert>{packErrorMessage(save.error)}</FormAlert>}
            {dirty && !complete && <p className="text-text-muted type-meta">{COPY.required}</p>}

            <div className="grid gap-x-5 gap-y-5 md:grid-cols-2">
              <TextField
                label={COPY.name}
                value={form.name}
                maxLength={40}
                onChange={(e) => set({ name: e.target.value })}
              />
              <TextField
                label={COPY.code}
                value={form.code}
                maxLength={30}
                readOnly={pack !== null}
                onChange={(e) => set({ code: e.target.value.toUpperCase().replace(/\s/g, '_') })}
                hint={COPY.codeHint}
                spellCheck={false}
              />
              <TextField
                label={COPY.price}
                type="number"
                min={1}
                inputMode="numeric"
                value={form.price}
                onChange={(e) => set({ price: e.target.value })}
              />
              <SelectField
                label={COPY.limit}
                placeholder={COPY.limits.NONE}
                options={[
                  { value: 'NONE', label: COPY.limits.NONE },
                  { value: 'ONCE_PER_LUNAR_CYCLE', label: COPY.limits.ONCE_PER_LUNAR_CYCLE },
                ]}
                value={form.purchaseLimit}
                onValueChange={(v) => set({ purchaseLimit: v as Form['purchaseLimit'] })}
              />
              <TextField
                label={COPY.release}
                type="date"
                value={form.release}
                onChange={(e) => set({ release: e.target.value })}
                hint={COPY.releaseHint}
              />
              <TextField
                label={COPY.order}
                type="number"
                min={0}
                inputMode="numeric"
                value={form.sortOrder}
                onChange={(e) => set({ sortOrder: e.target.value })}
                hint={COPY.orderHint}
              />
            </div>
            <TextField
              label={COPY.role}
              value={form.role}
              maxLength={120}
              onChange={(e) => set({ role: e.target.value })}
              hint={COPY.roleHint}
            />

            <section className="flex flex-col gap-4 border-t border-line-soft pt-5">
              <h2 className="type-eyebrow tracking-[0.14em] text-gold uppercase">
                {COPY.structure}
              </h2>
              <div className="flex flex-wrap gap-x-5 gap-y-4">
                {SLOT_ORDER.map((type) => (
                  <Stepper
                    key={type}
                    label={SLOT_LABELS[type][1]}
                    value={form.counts[type]}
                    onChange={(n) => set({ counts: { ...form.counts, [type]: n } })}
                  />
                ))}
              </div>
              <div className="flex flex-wrap items-center gap-x-3 gap-y-2">
                {slots.length > 0 && <SlotTokens slots={slots} />}
                <span className="text-text-soft type-meta">
                  <b className="text-text">{COPY.cards(slots.length)}</b>
                  {hasStar && ` · ${COPY.starNote}`}
                </span>
              </div>
            </section>

            <section className="flex flex-col gap-4 border-t border-line-soft pt-5">
              <h2 className="type-eyebrow tracking-[0.14em] text-gold uppercase">{COPY.star}</h2>
              {hasStar ? (
                <>
                  <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
                    {STAR_TIERS.map(({ tier, label, color }) => (
                      <TextField
                        key={tier}
                        label={label}
                        type="number"
                        min={0}
                        max={100}
                        step={0.01}
                        inputMode="decimal"
                        value={form.odds[tier]}
                        onChange={(e) => set({ odds: { ...form.odds, [tier]: e.target.value } })}
                        suffix={
                          <span className="flex items-center gap-1.5 text-text-muted">
                            <span aria-hidden="true" className={`rounded-xs size-2 ${color}`} />%
                          </span>
                        }
                      />
                    ))}
                  </div>
                  <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
                    <span
                      aria-hidden="true"
                      className="flex h-2 min-w-48 flex-1 overflow-hidden rounded-full bg-text-muted/20"
                    >
                      {STAR_TIERS.map(({ tier, color }) => (
                        <span
                          key={tier}
                          className={color}
                          style={{
                            width: `${Math.min(100, Math.max(0, Number(form.odds[tier]) || 0))}%`,
                          }}
                        />
                      ))}
                    </span>
                    <span
                      aria-live="polite"
                      className={`flex items-center gap-1.5 type-meta-strong ${sumOk ? 'text-success' : 'text-danger-soft'}`}
                    >
                      <Icon name={sumOk ? 'conferma' : 'errore'} size={16} />
                      {sumOk ? COPY.sumOk : COPY.sumWrong(sum)}
                    </span>
                  </div>
                </>
              ) : (
                <p className="text-text-muted type-meta">{COPY.noStar}</p>
              )}
            </section>

            {pack && (
              <section className="flex flex-col gap-3 border-t border-line-soft pt-5">
                {!pack.active && <p className="text-text-soft type-meta">{COPY.retiredNote}</p>}
                {stateError && !confirm && <FormAlert>{packErrorMessage(stateError)}</FormAlert>}
                <div className="flex flex-wrap gap-3">
                  {pack.active ? (
                    <TertiaryButton
                      tone="risk"
                      icon="chiudi"
                      onClick={() => {
                        retire.reset()
                        setConfirm('retire')
                      }}
                    >
                      {COPY.retire}
                    </TertiaryButton>
                  ) : (
                    <>
                      <TertiaryButton
                        icon="ricicla"
                        disabled={restore.isPending}
                        onClick={() =>
                          restore.mutate(pack.id, {
                            onSuccess: () => toast({ tone: 'success', title: COPY.restored }),
                          })
                        }
                      >
                        {COPY.restore}
                      </TertiaryButton>
                      <TertiaryButton
                        tone="risk"
                        icon="elimina"
                        onClick={() => {
                          remove.reset()
                          setConfirm('remove')
                        }}
                      >
                        {COPY.remove}
                      </TertiaryButton>
                    </>
                  )}
                </div>
              </section>
            )}
          </div>
        </TilePanel>

        {/* Anteprima: il pannello del Negozio, solo da guardare */}
        <aside aria-label={COPY.preview} className="flex flex-col gap-3 xl:min-h-0">
          <span className="text-center type-eyebrow tracking-[0.14em] text-gold uppercase">
            {COPY.preview}
          </span>
          <div inert className="flex xl:min-h-0">
            <PackPanel pack={preview} balance={credits} onOpen={() => undefined} />
          </div>
        </aside>
      </div>

      {confirm && pack && (
        <Dialog
          label={confirm === 'retire' ? COPY.retire : COPY.remove}
          onClose={() => setConfirm(null)}
          className="max-w-[30rem]"
        >
          <div className="flex flex-col gap-4 px-6 pt-8 pb-6 md:px-8">
            <h2 className="pr-12 type-h2-m text-text md:type-h2">
              {confirm === 'retire' ? COPY.retire : COPY.remove}: {pack.name}
            </h2>
            <p className="text-text-soft type-body">
              {confirm === 'retire' ? COPY.retireText : COPY.removeText}
            </p>
            {(confirm === 'retire' ? retire : remove).isError && (
              <FormAlert>
                {packErrorMessage((confirm === 'retire' ? retire : remove).error)}
              </FormAlert>
            )}
            <div className="flex flex-wrap items-center justify-end gap-3">
              <SecondaryButton onClick={() => setConfirm(null)} className="w-36">
                {COPY.cancel}
              </SecondaryButton>
              <TertiaryButton
                tone="risk"
                icon={confirm === 'retire' ? 'chiudi' : 'elimina'}
                disabled={retire.isPending || remove.isPending}
                onClick={runConfirmed}
              >
                {confirm === 'retire' ? COPY.retire : COPY.remove}
              </TertiaryButton>
            </div>
          </div>
        </Dialog>
      )}
    </main>
  )
}
