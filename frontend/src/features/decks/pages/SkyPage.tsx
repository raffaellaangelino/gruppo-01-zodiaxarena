import { useSuspenseQueries } from '@tanstack/react-query'
import { useEffect, useRef, useState, type ReactNode } from 'react'
import { useSearchParams } from 'react-router'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { Dialog } from '@/components/overlay/Dialog'
import { useToast } from '@/components/overlay/toast'
import { MEDIA } from '@/config/breakpoints'
import { GoldButton } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { InlineError } from '@/components/ui/InlineError'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import type { Element, Faction, PlanetCode } from '@/domain/game'
import { PLANET_LABELS } from '@/domain/labels'
import { catalogQuery, type Catalog } from '@/features/cards/queries'
import { CollectionHeader } from '@/features/collection/components/CollectionHeader'
import { collectionQuery } from '@/features/collection/queries'
import type { OwnedCard } from '@/features/collection/types'
import { DeckSwitcher } from '@/features/decks/components/DeckSwitcher'
import { ElementBalance } from '@/features/decks/components/ElementBalance'
import { FactionBand } from '@/features/decks/components/FactionBand'
import { SkyPicker } from '@/features/decks/components/SkyPicker'
import { SkySlotTile } from '@/features/decks/components/SkySlotTile'
import { SkySlotCard } from '@/features/decks/components/SkySlotCard'
import { SkyWarnings } from '@/features/decks/components/SkyWarnings'
import { SKY_COPY } from '@/features/decks/messages'
import {
  useCreateDeck,
  useDeleteDeck,
  useDeckList,
  useDeckToEdit,
  useDeckValidation,
  useSaveDeck,
} from '@/features/decks/queries'
import type { EffectiveStatsDto } from '@/features/decks/dto'
import {
  SKY_LAYOUT,
  elementCounts,
  readProblems,
  sameSlots,
  skyBonus,
  slotCards,
  type SkySlots,
  type SkyWarning,
  type ServerProblem,
} from '@/features/decks/sky'
import type { DeckSlot } from '@/features/decks/types'
import { usePlayerSummary } from '@/features/player/queries'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { ApiError } from '@/lib/http'

const COPY = SKY_COPY
const EMPTY_SKY_SLOTS: SkySlots = {
  SOLE: null,
  LUNA: null,
  MARTE: null,
  GIOVE: null,
  SATURNO: null,
  MERCURIO: null,
  VENERE: null,
  ASCENDANT: null,
}

/** Un Cielo da mostrare: uno salvato, oppure la bozza di un Cielo nuovo. */
type SkyView = { kind: 'deck'; id: number } | { kind: 'draft'; returnTo: number | null }

/**
 * Collezione · Il tuo Cielo (S07, tavole Collezione-Cielo, -Problemi, -Errore). In alto i tuoi
 * Cieli, tutti a vista (fino al limite del backend); sotto, il Cielo aperto. All'ingresso si apre
 * quello con cui giochi le sfide. Un Cielo nuovo è una bozza: esiste solo quando premi Salva, e
 * Annulla torna al Cielo di prima. Un Cielo si può eliminare, tranne l'ultimo.
 */
export function SkyPage() {
  const { faction, deckIds } = usePlayerSummary()
  const decks = useDeckList()
  const [view, setView] = useState<SkyView | null>(null)
  // "Usa nel Cielo" dal dettaglio di una carta: la carta entra nel Cielo con cui giochi, da salvare.
  // Si legge una volta e si toglie dall'indirizzo, così ricaricando non si rimette.
  const [params, setParams] = useSearchParams()
  const [incoming] = useState(() => Number(params.get('carta')) || null)
  useEffect(() => {
    if (params.has('carta'))
      setParams(
        (p) => {
          p.delete('carta')
          return p
        },
        { replace: true },
      )
  }, [params, setParams])
  const active = decks.items.find((d) => d.id === deckIds[0])?.id
  const fallback = active ?? decks.items[0]?.id ?? null
  // Un Cielo scelto che non c'è più (eliminato) lascia il posto a quello attivo
  const current: SkyView | null =
    view && (view.kind === 'draft' || decks.items.some((d) => d.id === view.id))
      ? view
      : fallback !== null
        ? { kind: 'deck', id: fallback }
        : null

  const remove = useDeleteDeck()
  const [deleting, setDeleting] = useState<{ id: number; name: string } | null>(null)

  // Il nome del Cielo apre il pannello "I tuoi Cieli": scegliere, crearne uno, eliminarne uno
  const switcher: SwitcherRender = (locked, name) => (
    <DeckSwitcher
      name={name}
      decks={decks}
      current={current?.kind === 'deck' ? current.id : 'draft'}
      locked={locked}
      onSelect={(id) => setView({ kind: 'deck', id })}
      onNew={() =>
        setView({ kind: 'draft', returnTo: current?.kind === 'deck' ? current.id : null })
      }
      onDelete={(deck) => {
        remove.reset()
        setDeleting(deck)
      }}
    />
  )

  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-(--shell-top) pb-(--shell-bottom) xl:h-dvh xl:px-8">
      <title>{`${COPY.title} · Zodiax Arena`}</title>
      <PorticoBackdrop />
      <CollectionHeader />
      {current === null ? (
        <section className="flex flex-col items-center gap-3 py-16 text-center">
          <h2 className="type-h2 tracking-[0.08em] text-text uppercase">{COPY.noDeck.title}</h2>
          <p className="max-w-[28rem] text-text-muted type-body">{COPY.noDeck.text}</p>
          <GoldButton
            onClick={() => setView({ kind: 'draft', returnTo: null })}
            className="mt-2 w-60"
          >
            {COPY.createDeck}
          </GoldButton>
        </section>
      ) : current.kind === 'draft' ? (
        <DraftSky
          key="draft"
          faction={faction}
          number={decks.items.length + 1}
          switcher={switcher}
          onCreated={(id) => setView({ kind: 'deck', id })}
          onDiscard={() =>
            setView(current.returnTo !== null ? { kind: 'deck', id: current.returnTo } : null)
          }
        />
      ) : (
        <SavedSky
          key={current.id}
          deckId={current.id}
          faction={faction}
          switcher={switcher}
          // Solo il Cielo aperto all'ingresso: cambiando Cielo la carta non ci va
          incoming={view === null ? incoming : null}
        />
      )}

      {deleting && (
        <Dialog
          sheet
          label={COPY.deleteTitle(deleting.name)}
          onClose={() => setDeleting(null)}
          className="max-w-[30rem]"
        >
          <div className="flex flex-col gap-4 px-6 pt-8 pb-6 md:px-8">
            <h2 className="pr-12 type-h2-m text-text md:type-h2">
              {COPY.deleteTitle(deleting.name)}
            </h2>
            <p className="text-text-soft type-body">{COPY.deleteText}</p>
            {remove.isError && (
              <p className="text-warning type-meta-strong" role="alert">
                {remove.error instanceof ApiError && remove.error.code === 'LAST_DECK'
                  ? COPY.lastDeck
                  : COPY.deleteFailed}
              </p>
            )}
            <div className="flex flex-wrap items-center justify-end gap-3 max-sm:flex-nowrap max-sm:[&>*]:min-w-0 max-sm:[&>*]:flex-1">
              <SecondaryButton onClick={() => setDeleting(null)} className="w-36">
                {COPY.cancel}
              </SecondaryButton>
              <TertiaryButton
                tone="risk"
                icon="elimina"
                disabled={remove.isPending}
                onClick={() =>
                  remove.mutate(deleting.id, {
                    onSuccess: () => {
                      // Se era quello aperto, si torna al Cielo con cui giochi
                      if (current?.kind === 'deck' && current.id === deleting.id) setView(null)
                      setDeleting(null)
                    },
                  })
                }
              >
                {COPY.deleteConfirm}
              </TertiaryButton>
            </div>
          </div>
        </Dialog>
      )}
    </main>
  )
}

/** Disegna il pannello dei Cieli sul nome, sapendo se ci sono modifiche non salvate. */
type SwitcherRender = (locked: boolean, name: string) => ReactNode

/** Un Cielo salvato: si modifica e si salva. */
function SavedSky({
  deckId,
  faction,
  switcher,
  incoming,
}: {
  deckId: number
  faction: Faction | null
  switcher: SwitcherRender
  /** Carta da mettere nella sua casella all'apertura ("Usa nel Cielo"). */
  incoming: number | null
}) {
  const saved = useDeckToEdit(deckId)
  const save = useSaveDeck(deckId)
  return (
    <SkyEditor
      saved={saved}
      faction={faction}
      switcher={switcher}
      incoming={incoming}
      mutation={save}
      onSave={(body, done) => save.mutate(body, { onSuccess: done })}
    />
  )
}

/** Un Cielo nuovo: una bozza vuota che esiste solo quando la salvi; Annulla la butta. */
function DraftSky({
  faction,
  number,
  switcher,
  onCreated,
  onDiscard,
}: {
  faction: Faction | null
  number: number
  switcher: SwitcherRender
  onCreated: (id: number) => void
  onDiscard: () => void
}) {
  const create = useCreateDeck()
  const draft: EditableSky = {
    name: `${COPY.newDeckName} ${number}`,
    slots: EMPTY_SKY_SLOTS,
    valid: false,
    problems: [],
    elementBalance: {},
    effectiveStats: {},
  }
  return (
    <SkyEditor
      saved={draft}
      faction={faction}
      switcher={switcher}
      mutation={create}
      isDraft
      onSave={(body) => create.mutate(body, { onSuccess: (created) => onCreated(created.id) })}
      onDiscard={onDiscard}
    />
  )
}

/**
 * Il Cielo come lo legge l'editor: nome, caselle e, dal backend, validità, problemi, equilibrio e
 * valori delle creature nel Cielo (vuoti per una bozza).
 */
interface EditableSky {
  /** Id del Cielo salvato; manca per una bozza. */
  id?: number
  name: string
  slots: SkySlots
  valid: boolean
  problems: ServerProblem[]
  elementBalance: Record<string, number>
  effectiveStats: Record<string, EffectiveStatsDto>
}

/** Stato del salvataggio che l'editor mostra (errore, attesa, riuscito). */
interface SaveState {
  isPending: boolean
  isSuccess: boolean
  error: Error | null
  reset: () => void
}

/** Il costruttore di un Cielo: caselle, Fazione, avvisi, equilibrio e selettore. */
function SkyEditor({
  saved,
  faction,
  switcher,
  mutation: save,
  onSave,
  isDraft = false,
  onDiscard,
  incoming = null,
}: {
  saved: EditableSky
  faction: Faction | null
  switcher: SwitcherRender
  mutation: SaveState
  onSave: (body: { name: string; slots: SkySlots }, done: () => void) => void
  isDraft?: boolean
  onDiscard?: () => void
  /** Carta da mettere nella sua casella all'apertura ("Usa nel Cielo"): resta da salvare. */
  incoming?: number | null
}) {
  const [
    { data: catalog },
    {
      data: { owned },
    },
  ] = useSuspenseQueries({
    queries: [catalogQuery, collectionQuery],
  })
  const isDesktop = useMediaQuery(MEDIA.desktop)
  const isTablet = useMediaQuery(MEDIA.tablet)
  const [placed] = useState(() => placeCard(saved.slots, incoming, catalog, owned))
  const [name, setName] = useState(saved.name)
  const [slots, setSlots] = useState<SkySlots>(placed?.slots ?? saved.slots)
  const [editingName, setEditingName] = useState(false)
  // Su desktop si apre la casella della carta appena messa; su telefono il selettore è una
  // finestra e si apre solo toccando
  const [selected, setSelected] = useState<DeckSlot | null>(
    placed && isDesktop ? placed.slot : null,
  )
  const [pickerElement, setPickerElement] = useState<Element | null>(null)

  // La carta è entrata nel Cielo ma non è salvata: lo dice un avviso, una volta
  const toast = useToast()
  const announced = useRef(false)
  useEffect(() => {
    if (!placed || announced.current) return
    announced.current = true
    toast({
      tone: 'info',
      title: COPY.placedTitle(placed.card),
      text: placed.replaced ? COPY.placedInstead(placed.replaced) : COPY.placedEmpty,
    })
  }, [placed, toast])
  // Su desktop la colonna di destra non resta vuota: senza una scelta è aperto il Sole, come nella
  // tavola Collezione-Cielo. Su telefono e tablet la finestra si apre solo toccando una casella.
  const active = selected ?? (isDesktop ? 'SOLE' : null)

  const changed = name.trim() !== saved.name || !sameSlots(slots, saved.slots)
  // Una bozza è sempre da salvare (o da buttare con Annulla)
  const dirty = isDraft || changed
  // La validità la decide il backend: senza modifiche è quella del Cielo salvato, con modifiche
  // in corso il controllo senza salvare (`POST /api/decks/validate`), poco dopo l'ultimo cambio
  const validation = useDeckValidation({ name: name.trim() || saved.name, slots }, dirty)
  const check = dirty ? (validation.data ?? null) : saved
  const checkUnavailable = dirty && validation.isError && !validation.isFetching
  // Esito vecchio mentre arriva il nuovo: si attenua (non si cambia finché non arriva)
  const checkStale =
    dirty && check !== null && (validation.isPlaceholderData || validation.isFetching)
  const { warnings, others: serverProblems } = check
    ? readProblems(check.problems, slots, check.elementBalance)
    : { warnings: [], others: [] }
  const problemCount = warnings.length + serverProblems.length
  const cards = slotCards(slots, catalog)
  const counts = elementCounts(slots, catalog)
  const creaturesComplete = SKY_LAYOUT.every((s) => s === 'ASCENDANT' || slots[s] !== null)
  const benefiting = faction
    ? SKY_LAYOUT.filter((s) => s !== 'ASCENDANT' && cards[s]?.element === faction.element).length
    : 0
  const ascendant = cards.ASCENDANT
  const ascendantTargets = ascendant
    ? SKY_LAYOUT.filter((s) => s !== 'ASCENDANT' && cards[s]?.sign === ascendant.sign).map(
        (s) => cards[s]?.name ?? '',
      )
    : []

  /**
   * I bonus di una creatura nel Cielo (elemento, Dio, Ascendente, Casa I), dall'engine. Valgono per
   * il Cielo salvato: se la casella o l'Ascendente sono cambiati, si sapranno dopo il salvataggio.
   */
  const bonusOf = (slot: DeckSlot): { atk: number; def: number } | 'afterSave' | undefined => {
    const id = slots[slot]
    if (id === null || slot === 'ASCENDANT') return undefined
    const fresh = !isDraft && id === saved.slots[slot] && slots.ASCENDANT === saved.slots.ASCENDANT
    if (!fresh) return 'afterSave'
    const stats = saved.effectiveStats[String(id)]
    return stats ? skyBonus(stats) : undefined
  }

  /** Apre una casella nel selettore: colonna a destra su desktop, finestra sotto i 1280 px. */
  const open = (slot: DeckSlot, element: Element | null = null) => {
    setSelected(slot)
    setPickerElement(element)
  }

  // Il Cielo salvato su cui il backend calcola i candidati (un Cielo nuovo non ne ha)
  const savedRef = !isDraft && saved.id !== undefined ? { id: saved.id, slots: saved.slots } : null

  /** Il selettore della casella aperta; nella finestra, scelta la carta, la finestra si chiude. */
  const picker = (inSheet: boolean, slot: DeckSlot | null) => (
    <SkyPicker
      key={`${slot}-${pickerElement}`}
      slot={slot}
      slots={slots}
      saved={savedRef}
      faction={faction}
      catalog={catalog}
      owned={owned}
      initialElement={pickerElement}
      inSheet={inSheet}
      onPick={(cardId) => {
        if (!slot) return
        setSlots((s) => ({ ...s, [slot]: cardId }))
        if (inSheet) setSelected(null)
      }}
    />
  )

  const fix = (warning: SkyWarning) => {
    if (warning.kind === 'MISSING') return open(warning.slots[0])
    if (warning.kind === 'ELEMENT_TOO_MANY') {
      const slot = SKY_LAYOUT.find(
        (s) => s !== 'ASCENDANT' && cards[s]?.element === warning.element,
      )
      return slot && open(slot)
    }
    // Manca un elemento: si propone di cambiare una carta dell'elemento più presente.
    const most = (Object.keys(counts) as Element[]).sort((a, b) => counts[b] - counts[a])[0]
    const slot = SKY_LAYOUT.find((s) => s !== 'ASCENDANT' && cards[s]?.element === most)
    return slot && open(slot, warning.element)
  }

  const submit = () =>
    onSave({ name: name.trim() || saved.name, slots }, () => setEditingName(false))

  const cancel = () => {
    if (isDraft) return onDiscard?.()
    setName(saved.name)
    setSlots(saved.slots)
    setSelected(null)
    save.reset()
  }

  const saveError =
    save.error instanceof ApiError && save.error.code === 'CARD_NOT_OWNED'
      ? COPY.notOwned
      : save.error
        ? COPY.saveFailed
        : null

  return (
    // Su desktop la pagina sta in uno schermo: la riga del titolo (con Annulla e Salva) resta
    // ferma, sotto scorrono Fazione, caselle, avvisi ed equilibrio; il selettore è alto quanto lo spazio
    <div
      className={`mt-8 grid gap-7 max-md:mt-5 xl:min-h-0 ${dirty && !isDesktop ? 'pb-24' : 'pb-4 md:pb-10'} xl:flex-1 xl:grid-cols-[minmax(0,1fr)_30rem] xl:pb-8`}
    >
      <div className="flex min-w-0 flex-col gap-4 xl:min-h-0">
        <div className="flex shrink-0 flex-wrap items-center gap-x-4 gap-y-3">
          {editingName ? (
            <input
              aria-label={COPY.nameLabel}
              value={name}
              maxLength={40}
              // Il campo compare quando il giocatore preme la matita: il focus segue la sua azione.
              ref={(el) => el?.focus()}
              onChange={(e) => setName(e.target.value)}
              onBlur={() => setEditingName(false)}
              onKeyDown={(e) => e.key === 'Enter' && setEditingName(false)}
              className="rounded-md h-10 min-w-0 border border-field-border bg-field-bg px-3 font-display text-[1.25rem] font-bold text-text"
            />
          ) : (
            <h2 className="flex items-center gap-1">
              {switcher(changed, name || saved.name)}
              <button
                type="button"
                aria-label={COPY.rename}
                onClick={() => setEditingName(true)}
                className="hit-area relative flex size-8 cursor-pointer items-center justify-center rounded-full border-0 bg-transparent text-gold-bright"
              >
                <Icon name="modifica" size={16} />
              </button>
            </h2>
          )}
          <CheckBadge
            state={
              checkUnavailable
                ? 'unavailable'
                : check === null
                  ? 'checking'
                  : check.valid && problemCount === 0
                    ? 'valid'
                    : 'problems'
            }
            count={problemCount}
            stale={checkStale}
          />
          <span className="text-text-muted type-meta" aria-live="polite">
            {dirty
              ? COPY.unsaved
              : !saved.valid
                ? COPY.notValidForChallenges
                : save.isSuccess
                  ? COPY.saved
                  : ''}
          </span>
          {/* Su desktop Annulla e Salva stanno nella riga del titolo; sotto i 1280 px in una barra
              ferma in fondo, sopra la navigazione, che compare solo con modifiche da salvare */}
          <span
            className={
              isDesktop
                ? 'ml-auto flex items-center gap-3'
                : dirty
                  ? 'backdrop-blur-sm fixed inset-x-0 bottom-(--shell-bottom) z-30 flex items-center gap-3 border-t border-line-soft bg-bg-deep/95 px-4 py-3 motion-safe:animate-enter md:justify-end'
                  : 'hidden'
            }
          >
            <SecondaryButton
              onClick={cancel}
              disabled={!dirty || save.isPending}
              className="w-32 max-md:flex-1"
            >
              {COPY.cancel}
            </SecondaryButton>
            <GoldButton
              onClick={submit}
              disabled={!dirty}
              busy={save.isPending}
              className="w-32 max-md:flex-1"
            >
              {save.isPending ? COPY.saving : COPY.save}
            </GoldButton>
          </span>
        </div>
        {saveError && <InlineError message={saveError} onRetry={submit} />}

        <div className="flex flex-col gap-4 xl:-mx-4 xl:-mt-2 xl:min-h-0 xl:flex-1 xl:[scrollbar-width:none] xl:overflow-y-auto xl:overscroll-contain xl:px-4 xl:pt-4 xl:pb-3 xl:[&::-webkit-scrollbar]:hidden">
          <FactionBand faction={faction} benefiting={benefiting} compact={!isTablet} />

          {/* Telefono: le otto caselle come un mazzo, griglia 4 × 2 (prima una lista lunga 1700 px) */}
          {!isTablet && (
            <ul className="grid grid-cols-4 gap-x-2 gap-y-2">
              {SKY_LAYOUT.map((slot) => (
                <li key={slot} className="min-w-0">
                  <SkySlotCard
                    slot={slot}
                    card={cards[slot]}
                    bonus={bonusOf(slot)}
                    ascendantTargets={slot === 'ASCENDANT' ? ascendantTargets.length : 0}
                    onSelect={() => open(slot)}
                  />
                </li>
              ))}
            </ul>
          )}

          <ul className="grid gap-3 max-md:hidden md:grid-cols-2">
            {SKY_LAYOUT.map((slot) => (
              <li key={slot}>
                <SkySlotTile
                  slot={slot}
                  card={cards[slot]}
                  bonus={bonusOf(slot)}
                  selected={active === slot}
                  ascendantTargets={slot === 'ASCENDANT' ? ascendantTargets : undefined}
                  onSelect={() => open(slot)}
                />
              </li>
            ))}
          </ul>

          {checkUnavailable && (
            <InlineError
              message={COPY.checkUnavailable}
              onRetry={() => void validation.refetch()}
            />
          )}
          <SkyWarnings warnings={warnings} serverProblems={serverProblems} onFix={fix} />
          <ElementBalance counts={counts} complete={creaturesComplete} compact={!isTablet} />
        </div>
      </div>

      {isDesktop ? (
        // L'altezza la dà la colonna di sinistra: il pannello finisce con l'ultimo blocco
        // (Equilibrio degli elementi) e la lista scorre dentro, senza allungare la pagina.
        <div className="relative min-h-[28rem]">
          <div className="absolute inset-0">{picker(false, active)}</div>
        </div>
      ) : (
        selected && (
          // Telefono: il selettore sale dal basso, alto quanto le carte che propone
          <Dialog
            sheet
            label={COPY.picker.title(
              selected === 'ASCENDANT'
                ? "l'Ascendente"
                : selected === 'SOLE'
                  ? 'il Sole'
                  : selected === 'LUNA'
                    ? 'la Luna'
                    : PLANET_LABELS[selected as PlanetCode],
            )}
            onClose={() => setSelected(null)}
            className="max-w-[36rem]"
          >
            {picker(true, selected)}
          </Dialog>
        )
      )}
    </div>
  )
}

/**
 * Lo stato del Cielo accanto al nome: valido, quanti problemi, controllo in corso o non
 * disponibile (engine fermo). Mentre arriva un esito nuovo quello di prima si attenua.
 */
function CheckBadge({
  state,
  count,
  stale,
}: {
  state: 'valid' | 'problems' | 'checking' | 'unavailable'
  count: number
  stale: boolean
}) {
  const view = {
    valid: { tone: 'text-success inset-ring-success/60', icon: 'conferma', text: COPY.valid },
    problems: {
      tone: 'text-warning inset-ring-warning/60',
      icon: 'avviso',
      text: COPY.problems(count),
    },
    checking: { tone: 'text-text-muted inset-ring-text/25', icon: 'scadenza', text: COPY.checking },
    unavailable: {
      tone: 'text-text-muted inset-ring-text/25',
      icon: 'avviso',
      text: COPY.checkUnavailableShort,
    },
  }[state] as { tone: string; icon: 'conferma' | 'avviso' | 'scadenza'; text: string }
  return (
    <span
      className={`inline-flex h-7 items-center gap-1.5 rounded-pill px-3 inset-ring transition-opacity duration-(--za-dur-fast) type-meta-strong ${view.tone} ${stale ? 'opacity-60' : ''}`}
    >
      <Icon name={view.icon} size={14} />
      {view.text}
    </span>
  )
}

/**
 * Mette una carta nella sua casella ("Usa nel Cielo"): la casella del suo pianeta, o l'Ascendente.
 * Niente se la carta non c'è, non è tua o è già lì.
 *
 * @param slots Le caselle del Cielo salvato.
 * @param cardId La carta da usare.
 * @param catalog Il catalogo.
 * @param owned Le carte possedute.
 * @returns Le caselle nuove, la casella, il nome della carta e di quella che c'era; `null` se niente cambia.
 */
function placeCard(
  slots: SkySlots,
  cardId: number | null,
  catalog: Catalog,
  owned: ReadonlyMap<number, OwnedCard>,
): { slots: SkySlots; slot: DeckSlot; card: string; replaced: string | null } | null {
  const card = cardId !== null ? catalog.byId.get(cardId) : undefined
  if (!card || !owned.has(card.id)) return null
  const slot: DeckSlot | null = card.type === 'ASCENDANT' ? 'ASCENDANT' : card.planet
  if (!slot || slots[slot] === card.id) return null
  const before = slots[slot]
  return {
    slots: { ...slots, [slot]: card.id },
    slot,
    card: card.name,
    replaced: before !== null ? (catalog.byId.get(before)?.name ?? null) : null,
  }
}
