import { useEffect, useLayoutEffect, useRef } from 'react'
import { useSearchParams } from 'react-router'
import { ScrollPanel } from '@/components/panels/ScrollPanel'
import { FormAlert } from '@/components/ui/FormAlert'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { SelectField } from '@/components/ui/SelectField'
import { ChallengesEmptyState } from '@/features/challenges/components/ChallengesEmptyState'
import {
  HISTORY_COLUMNS,
  HistoryRow,
  HistoryRowSkeleton,
} from '@/features/challenges/components/HistoryRow'
import { HISTORY_COPY as COPY } from '@/features/challenges/messages'
import { useMatchHistory } from '@/features/matches/queries'
import type { MatchOutcome } from '@/features/matches/types'
import { useRecentOpponents } from '@/features/players/queries'
import { useLoadMore } from '@/hooks/useLoadMore'

const ALL = 'ALL'

/** Esiti filtrabili, nell'ordine della tavola. */
const OUTCOMES: MatchOutcome[] = ['WIN', 'LOSS', 'DRAW']

/** Righe segnaposto: al primo caricamento riempiono il pannello, in fondo ne bastano poche. */
const FIRST_SKELETONS = 8
const NEXT_SKELETONS = 3

/** Dove si ricorda il punto della lista, per filtri (resta per la scheda del browser). */
const scrollKey = (result: string, opponent: string) => `za.storico.scroll.${result}.${opponent}`

/**
 * Sfide · Storico (tavola Sfide-Storico, F12): tutte le partite giocate, dalla più recente, con
 * esito, come è finita, PV finali e il Rotolo da riguardare. Filtri per esito e per avversario
 * (tra quelli recenti: il backend filtra per giocatore, non per nome).
 *
 * Le partite non ancora viste mostrano "Da vedere" senza esito. Con un filtro per esito non
 * compaiono: comparire tra le "Vittorie" svelerebbe come è andata.
 *
 * Caricamento come nelle liste lunghe dei giochi:
 * - le partite arrivano a pagine (20) e la successiva parte con largo anticipo mentre si scorre,
 *   così di solito è già lì quando ci si arriva; intanto in fondo ci sono righe segnaposto della
 *   stessa forma, e le righe nuove entrano con una dissolvenza;
 * - con un filtro che nasconde righe si continua a caricare finché il pannello non è pieno;
 * - cambiando filtro l'elenco di prima resta, attenuato, finché arriva il nuovo;
 * - filtri nell'indirizzo e punto della lista ricordato: tornando dal Rotolo si ritrova tutto
 *   com'era (F12);
 * - se una pagina non arriva, in fondo c'è "Riprova".
 *
 * La colonna dei crediti della tavola manca: lo storico del backend non li manda.
 */
export function ChallengesHistoryPage() {
  const [params, setParams] = useSearchParams()
  const result = params.get('esito') ?? ALL
  const opponent = params.get('avversario') ?? ALL
  const setFilter = (name: 'esito' | 'avversario', value: string) =>
    setParams(
      (prev) => {
        const next = new URLSearchParams(prev)
        if (value === ALL) next.delete(name)
        else next.set(name, value)
        return next
      },
      { replace: true },
    )

  const opponents = useRecentOpponents()
  const filters = {
    result: OUTCOMES.includes(result as MatchOutcome) ? (result as MatchOutcome) : null,
    opponentId: opponent === ALL || !Number(opponent) ? null : Number(opponent),
  }
  const history = useMatchHistory(filters)
  const items = history.data?.pages.flatMap((page) => page.items) ?? []
  const shown = filters.result ? items.filter((item) => item.seen) : items
  const filtered = filters.result !== null || filters.opponentId !== null
  const nextFailed = history.isFetchNextPageError
  const sentinel = useLoadMore<HTMLLIElement>(
    history.hasNextPage && !history.isFetching && !nextFailed,
    () => void history.fetchNextPage(),
  )

  // Il punto della lista: si salva mentre si scorre e si rimette quando i dati sono pronti
  const box = useRef<HTMLDivElement>(null)
  const key = scrollKey(result, opponent)
  const ready = history.isSuccess && !history.isPlaceholderData
  const restored = useRef<string | null>(null)
  useLayoutEffect(() => {
    const list = box.current?.querySelector('ul')
    if (!ready || !list || restored.current === key) return
    restored.current = key
    list.scrollTop = Number(sessionStorage.getItem(key)) || 0
  }, [ready, key])
  useEffect(() => {
    const list = box.current?.querySelector('ul')
    if (!ready || !list) return
    let frame = 0
    const save = () => {
      cancelAnimationFrame(frame)
      frame = requestAnimationFrame(() => sessionStorage.setItem(key, String(list.scrollTop)))
    }
    list.addEventListener('scroll', save, { passive: true })
    return () => {
      cancelAnimationFrame(frame)
      list.removeEventListener('scroll', save)
    }
  }, [ready, key])

  if (history.isSuccess && items.length === 0 && !filtered && !history.isPlaceholderData) {
    return <ChallengesEmptyState {...COPY.empty} withAction />
  }

  return (
    <div className="flex min-h-0 flex-1 flex-col gap-4">
      <div className="flex shrink-0 flex-wrap items-center gap-x-4 gap-y-2">
        <SelectField
          variant="filter"
          label={COPY.outcome}
          placeholder={COPY.outcome}
          value={filters.result ?? ALL}
          onValueChange={(v) => setFilter('esito', v)}
          options={[
            { value: ALL, label: COPY.allOutcomes },
            ...OUTCOMES.map((o) => ({ value: o, label: COPY.outcomes[o] })),
          ]}
        />
        {opponents.length > 0 && (
          <SelectField
            variant="filter"
            label={COPY.opponent}
            placeholder={COPY.opponent}
            value={filters.opponentId === null ? ALL : String(filters.opponentId)}
            onValueChange={(v) => setFilter('avversario', v)}
            options={[
              { value: ALL, label: COPY.allOpponents },
              ...opponents.map(({ player }) => ({
                value: String(player.id),
                label: player.nickname,
              })),
            ]}
          />
        )}
        {filters.result && <p className="text-text-muted type-meta">{COPY.hiddenByFilter}</p>}
      </div>

      {history.isError && !history.data ? (
        <div className="flex flex-col items-start gap-3">
          <FormAlert>{COPY.failed}</FormAlert>
          <SecondaryButton onClick={() => void history.refetch()} className="w-40">
            {COPY.retry}
          </SecondaryButton>
        </div>
      ) : (
        <div
          ref={box}
          aria-busy={history.isPending || history.isPlaceholderData}
          className="flex min-h-0 flex-col"
        >
          <ScrollPanel
            title={COPY.title}
            // Cambiando filtro l'elenco di prima resta, attenuato, finché arriva il nuovo
            className={`transition-opacity duration-(--za-dur-base) ${history.isPlaceholderData ? 'opacity-60' : ''}`}
            header={
              <div
                aria-hidden="true"
                className={`hidden pt-3 pb-2 type-eyebrow tracking-[0.12em] text-gold uppercase md:grid ${HISTORY_COLUMNS}`}
              >
                <span>{COPY.columns.when}</span>
                <span>{COPY.columns.opponent}</span>
                <span>{COPY.columns.outcome}</span>
                <span>{COPY.columns.how}</span>
                <span className="text-right">{COPY.columns.hp}</span>
                <span />
              </div>
            }
          >
            {history.isPending ? (
              // relative: il testo per gli screen reader resta dentro la lista che scorre
              <li className="relative">
                <span className="sr-only">{COPY.loading}</span>
                {Array.from({ length: FIRST_SKELETONS }, (_, i) => (
                  <HistoryRowSkeleton key={i} />
                ))}
              </li>
            ) : shown.length === 0 && !history.hasNextPage ? (
              <li className="py-6 text-text-muted type-body">{COPY.emptyFiltered}</li>
            ) : (
              shown.map((item) => <HistoryRow key={item.id} item={item} />)
            )}
            {history.hasNextPage &&
              (nextFailed ? (
                <li className="flex flex-wrap items-center justify-center gap-4 border-t border-line-soft py-4">
                  <span className="text-text-muted type-meta">{COPY.moreFailed}</span>
                  <SecondaryButton onClick={() => void history.fetchNextPage()} className="w-40">
                    {COPY.retry}
                  </SecondaryButton>
                </li>
              ) : (
                // In fondo: le righe segnaposto e, invisibile, il punto che fa partire la pagina dopo
                <li ref={sentinel} className="relative">
                  <span className="sr-only" aria-live="polite">
                    {history.isFetchingNextPage ? COPY.loadingMore : ''}
                  </span>
                  {Array.from({ length: NEXT_SKELETONS }, (_, i) => (
                    <HistoryRowSkeleton key={i} />
                  ))}
                </li>
              ))}
          </ScrollPanel>
        </div>
      )}
    </div>
  )
}
