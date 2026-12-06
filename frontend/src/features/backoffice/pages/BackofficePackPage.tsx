import { useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import { PATHS, backofficePackPath } from '@/app/paths'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { FormAlert } from '@/components/ui/FormAlert'
import { Icon } from '@/components/ui/Icon'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { SelectField } from '@/components/ui/SelectField'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import { TextField } from '@/components/ui/TextField'
import type { BackofficePack } from '@/features/backoffice/api'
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
import { Stepper } from '@/features/backoffice/components/Stepper'
import { useUnsavedChanges } from '@/features/backoffice/components/unsavedGuardContext'
import { BACKOFFICE_COPY, packErrorMessage } from '@/features/backoffice/messages'
import {
  PACK_TONE,
  SLOT_ORDER,
  STAR_TIERS,
  oddsSum,
  packFormOf,
  packInputOf,
  packProblem,
  packStateOf,
  slotsOf,
  type PackForm,
} from '@/features/backoffice/packForm'
import { useBackofficePackActions, useBackofficePacks } from '@/features/backoffice/queries'
import { usePlayerSummary } from '@/features/player/queries'
import { PackPanel } from '@/features/shop/components/PackPanel'
import { SlotTokens } from '@/features/shop/components/SlotTokens'
import { SLOT_LABELS } from '@/features/shop/messages'
import type { ShopPack } from '@/features/shop/types'

const COPY = BACKOFFICE_COPY.packs

/**
 * Backoffice · Pacchetto (S13, tavole Backoffice-Pacchetti e -Errore, sullo schema comune delle
 * pagine di modifica). Sezioni: Generale (nome, codice, descrizione), Prezzo e disponibilità
 * (prezzo, limite, uscita, posizione), Struttura (un contatore per tipo di slot, con i gettoni),
 * La Stella (percentuali, barra e somma). A destra l'anteprima con il pannello vero del Negozio.
 * La barra Salva in fondo dice cosa manca (es. «Somma 98%: mancano 2 punti»); la zona pericolosa
 * ha Ritira, oppure Rimetti ed Elimina.
 *
 * Della tavola manca il campo «Set» (il backend non lo ha); il prezzo non ha vincoli oltre a
 * essere positivo.
 */
export function BackofficePackPage() {
  const { packId } = useParams()
  const packs = useBackofficePacks()
  const isNew = packId === undefined
  const pack = isNew ? null : (packs.find((p) => String(p.id) === packId) ?? null)
  if (!isNew && !pack)
    return (
      <EditPage
        title={COPY.notFound}
        header={
          <AdminHeader
            crumbs={[{ label: COPY.title, to: PATHS.backofficePacks }]}
            title={COPY.notFound}
          />
        }
      >
        {null}
      </EditPage>
    )
  return <PackEditor key={pack?.id ?? 'nuovo'} pack={pack} packs={packs} />
}

function PackEditor({ pack, packs }: { pack: BackofficePack | null; packs: BackofficePack[] }) {
  const navigate = useNavigate()
  const toast = useToast()
  const { credits } = usePlayerSummary()
  const { save, retire, restore, remove } = useBackofficePackActions()
  const nextOrder = Math.max(0, ...packs.map((p) => p.sortOrder)) + 1
  const initial = packFormOf(pack, nextOrder)
  const [form, setForm] = useState<PackForm>(initial)
  const [confirm, setConfirm] = useState<'retire' | 'remove' | null>(null)
  const [now] = useState(() => Date.now())
  const set = (patch: Partial<PackForm>) => {
    setForm((f) => ({ ...f, ...patch }))
    save.reset()
  }

  const changed = JSON.stringify(form) !== JSON.stringify(initial)
  const dirty = pack === null || changed
  const go = useUnsavedChanges(changed)
  const slots = slotsOf(form.counts)
  const hasStar = form.counts.STAR > 0
  const sum = oddsSum(form.odds)
  const sumOk = !hasStar || Math.abs(sum - 100) < 0.005
  const missing = packProblem(form, {
    missingName: COPY.missingName,
    missingCode: COPY.missingCode,
    missingPrice: COPY.missingPrice,
    missingOrder: COPY.missingOrder,
    missingCards: COPY.missingCards,
    missingOdds: COPY.sumWrong(sum),
  })
  const problem = missing ?? (save.isError ? packErrorMessage(save.error) : null)
  const title = pack?.name ?? COPY.newName

  const submit = () => {
    if (missing) return
    save.mutate(
      { id: pack?.id ?? null, input: packInputOf(form, pack, initial.release) },
      {
        onSuccess: (saved) => {
          setForm(packFormOf(saved, nextOrder))
          toast({ tone: 'success', title: pack ? COPY.saved : COPY.created, text: saved.name })
          if (!pack) navigate(backofficePackPath(saved.id), { replace: true })
        },
      },
    )
  }

  const runConfirmed = () => {
    if (!pack || !confirm) return
    const removing = confirm === 'remove'
    // mutateAsync: dopo l'eliminazione l'elenco si ricarica e questa pagina sparisce prima che
    // un callback di mutate possa portare all'elenco; la promessa invece si risolve comunque
    void (removing ? remove : retire)
      .mutateAsync(pack.id)
      .then(() => {
        setConfirm(null)
        toast({ tone: 'success', title: removing ? COPY.removed : COPY.retired })
        if (removing) navigate(PATHS.backofficePacks, { replace: true })
      })
      .catch(() => undefined)
  }
  const stateError = retire.error ?? restore.error ?? remove.error
  const state = pack ? packStateOf(pack, now) : null

  const price = Number(form.price)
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
    <EditPage
      title={title}
      header={
        <AdminHeader
          crumbs={[{ label: COPY.title, to: PATHS.backofficePacks }, { label: title }]}
          title={title}
          meta={state && <StatusBadge tone={PACK_TONE[state]}>{COPY.state[state]}</StatusBadge>}
          description={pack ? COPY.line(pack.slots.length, pack.price) : COPY.newText}
        />
      }
      aside={
        <>
          <AsideTitle>{COPY.preview}</AsideTitle>
          <div inert className="flex">
            <PackPanel pack={preview} balance={credits} onOpen={() => undefined} />
          </div>
          <p className="text-center text-text-muted type-caption">{COPY.previewNote}</p>
        </>
      }
    >
      <FormSection title={COPY.general} description={COPY.generalText}>
        <div className="grid gap-x-5 gap-y-5 md:grid-cols-2">
          <TextField
            label={COPY.name}
            value={form.name}
            maxLength={40}
            onChange={(e) => set({ name: e.target.value })}
          />
          {pack ? (
            <LockedField label={COPY.code} value={form.code} hint={COPY.codeLocked} />
          ) : (
            <TextField
              label={COPY.code}
              value={form.code}
              maxLength={30}
              onChange={(e) => set({ code: e.target.value.toUpperCase().replace(/\s/g, '_') })}
              hint={COPY.codeHint}
              spellCheck={false}
            />
          )}
        </div>
        <TextField
          label={COPY.role}
          value={form.role}
          maxLength={120}
          onChange={(e) => set({ role: e.target.value })}
          hint={COPY.roleHint}
        />
      </FormSection>

      <FormSection title={COPY.sale} description={COPY.saleText}>
        <div className="grid gap-x-5 gap-y-5 md:grid-cols-2">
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
            onValueChange={(v) => set({ purchaseLimit: v as PackForm['purchaseLimit'] })}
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
      </FormSection>

      <FormSection title={COPY.structure} description={COPY.structureText}>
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
        <div className="flex flex-wrap items-center gap-x-3 gap-y-2 border-t border-line-soft pt-4">
          {slots.length > 0 && <SlotTokens slots={slots} />}
          <span className="text-text-soft type-meta">
            <b className="text-text">{COPY.cards(slots.length)}</b>
            {hasStar && ` · ${COPY.starNote}`}
          </span>
        </div>
      </FormSection>

      <FormSection title={COPY.star} description={hasStar ? COPY.starText : COPY.noStar}>
        {hasStar && (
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
                      <span aria-hidden="true" className={`size-2 rounded-thumb ${color}`} />%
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
        )}
      </FormSection>

      {pack && (
        <DangerZone>
          {stateError && !confirm && <FormAlert>{packErrorMessage(stateError)}</FormAlert>}
          {pack.active ? (
            <DangerAction
              title={COPY.retire}
              text={COPY.retireText}
              action={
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
              }
            />
          ) : (
            <>
              <DangerAction
                title={COPY.restore}
                text={COPY.retiredNote}
                action={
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
                }
              />
              <DangerAction
                title={COPY.remove}
                text={COPY.removeText}
                action={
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
                }
              />
            </>
          )}
        </DangerZone>
      )}

      <SaveBar
        visible={dirty}
        isNew={pack === null}
        problem={problem}
        saving={save.isPending}
        canSave={dirty && missing === null}
        saveLabel={pack ? COPY.save : COPY.create}
        onSave={submit}
        onCancel={() => (pack ? setForm(initial) : go(PATHS.backofficePacks))}
      />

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
    </EditPage>
  )
}
