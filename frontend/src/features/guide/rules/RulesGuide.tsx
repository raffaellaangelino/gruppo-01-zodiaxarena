import { useState, type ReactNode } from 'react'
import { useLocation, useNavigate } from 'react-router'
import { newChallengePath, PATHS } from '@/app/paths'
import ade from '@/assets/factions/dio-ade.webp'
import moire from '@/assets/guide/moire-256.webp'
import ermes from '@/assets/images/ermes.webp'
import { cardArtUrl } from '@/components/game/cardArt'
import { PageHeader } from '@/components/layout/PageHeader'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { Dialog } from '@/components/overlay/Dialog'
import { TilePanel } from '@/components/panels/TilePanel'
import { CreditAmount } from '@/components/ui/CreditAmount'
import { GoldButton, GoldLink } from '@/components/ui/GoldButton'
import { LineTitle } from '@/components/ui/LineTitle'
import { Medallion } from '@/components/ui/Medallion'
import { SecondaryButton } from '@/components/ui/SecondaryButton'
import { SelectField } from '@/components/ui/SelectField'
import { Switch } from '@/components/ui/Switch'
import { TertiaryButton } from '@/components/ui/TertiaryButton'
import {
  ascCode,
  BEATS,
  cardCode,
  di,
  ELC,
  ELS,
  glyph,
  godOf,
  GODS,
  HOUSES,
  HS,
  isAria,
  LANES,
  PB,
  PORD,
  roll,
  SB,
  SG,
  STEPS,
  type Elem,
  type Fighter,
  type GodName,
  type Planet,
  type Sign,
} from '@/features/guide/rules/data'
import { GOD_PORTRAITS } from '@/features/onboarding/godPortraits'
import './rules.css'

/** I dieci capitoli: id (anche nell'indirizzo, `#mazzo`), titolo, parte. */
const CHAPTERS = [
  { id: 'benvenuto', title: 'Benvenuto', part: 1 },
  { id: 'carta', title: 'Leggere una carta', part: 1 },
  { id: 'mazzo', title: 'Il mazzo', part: 1 },
  { id: 'sfida', title: 'La sfida', part: 1 },
  { id: 'fine', title: 'Come finisce', part: 1 },
  { id: 'bonus', title: 'I bonus', part: 2 },
  { id: 'elementi', title: 'Elementi', part: 2 },
  { id: 'fazioni', title: 'Fazioni', part: 2 },
  { id: 'case', title: 'Le 12 case', part: 2 },
  { id: 'collezione', title: 'Collezione', part: 2 },
] as const
const PART_LABEL = { 1: 'Parte 1 · Le basi', 2: 'Parte 2 · Approfondimenti' } as const

const GOD_IMG: Record<GodName, string> = {
  Efesto: GOD_PORTRAITS.EFESTO,
  Poseidone: GOD_PORTRAITS.POSEIDONE,
  Demetra: GOD_PORTRAITS.DEMETRA,
  Era: GOD_PORTRAITS.ERA,
  Ade: ade,
}

const TITLES: Record<string, string> = {
  benvenuto: 'Combatti con il tuo segno zodiacale!',
  carta: 'Ogni carta è un pianeta in un segno',
  mazzo: "Componi il tuo mazzo di 7 pianeti e l'Ascendente",
  sfida: 'Il combattimento',
  fine: 'Come finisce una partita',
  bonus: 'Costruisci una carta e guarda i bonus',
  elementi: 'Ogni elemento batte il successivo',
  fazioni: 'Il tuo Dio potenzia il suo elemento',
  case: "La casa dà a ogni carta un'abilità",
  collezione: 'Come cresce la tua collezione',
}
const LEADS: Record<string, string> = {
  mazzo:
    'Ogni mazzo ha una carta per pianeta: decidi tu in quale segno. Tocca una carta per cambiarla.',
  bonus:
    'In campo, ATK e DEF sono i valori stampati più i bonus. Cambia le scelte: la carta e le barre si aggiornano.',
  fazioni: 'La Fazione vale per tutti i tuoi mazzi.',
  case: 'Al lancio tutte le carte sono in Casa I. Ogni 3 mesi esce una nuova casa con 84 carte: stesse creature, abilità diverse. Ecco quando scatta ogni abilità.',
}

/** Proprietà di {@link RulesGuide}. */
export interface RulesGuideProps {
  /** `game`: nel gioco, sul portico. `public`: dentro la pagina pubblica (barra e piede suoi). */
  variant: 'game' | 'public'
}

/**
 * Guida: il regolamento per i giocatori di Giordano (`regolamento.html` su `main`) nello stile
 * del gioco. Dal suo restano contenuti e modo di spiegare: dieci capitoli in due parti, con la
 * carta da leggere punto per punto, il mazzo da comporre, lo scontro passo passo e la carta con le
 * barre dei bonus. Dal gioco: portico, testata, Tessere in vetro, titoli a linea, pulsanti d'oro.
 * Il capitolo aperto sta nell'indirizzo (`#mazzo`), così si può collegare e l'indietro del browser
 * funziona.
 */
export function RulesGuide({ variant }: RulesGuideProps) {
  const location = useLocation()
  const navigate = useNavigate()
  const fromHash = CHAPTERS.findIndex((c) => '#' + c.id === location.hash)
  const [cur, setCur] = useState(Math.max(fromHash, 0))
  const [menu, setMenu] = useState(false)
  // Indirizzo cambiato da fuori (indietro del browser, un collegamento): segue il capitolo
  const [lastHash, setLastHash] = useState(location.hash)
  if (location.hash !== lastHash) {
    setLastHash(location.hash)
    if (fromHash >= 0 && fromHash !== cur) {
      setCur(fromHash)
    }
  }

  const show = (i: number) => {
    const next = Math.max(0, Math.min(CHAPTERS.length - 1, i))
    setCur(next)
    const hash = '#' + CHAPTERS[next].id
    setLastHash(hash)
    void navigate({ hash }, { replace: true })
    window.scrollTo({ top: 0, behavior: 'instant' })
  }
  const chapter = CHAPTERS[cur]
  const last = cur === CHAPTERS.length - 1

  const index = (onPick: (i: number) => void) => (
    <nav aria-label="Capitoli" className="flex flex-col gap-1">
      {CHAPTERS.map((c, i) => (
        <span key={c.id} className="contents">
          {(i === 0 || i === 5) && (
            <span
              className={`mb-1 px-3 type-eyebrow tracking-[0.1em] whitespace-nowrap text-gold uppercase ${i === 5 ? 'mt-4' : ''}`}
            >
              {PART_LABEL[c.part]}
            </span>
          )}
          <button
            type="button"
            aria-current={i === cur ? 'step' : undefined}
            onClick={() => onPick(i)}
            className={`relative flex min-h-10 cursor-pointer items-center gap-3 border-0 bg-transparent px-3 text-left transition-colors type-body ${
              i === cur
                ? 'font-extrabold text-gold-bright before:absolute before:top-1/2 before:left-0 before:h-6 before:w-0.5 before:-translate-y-1/2 before:bg-gold-bright'
                : 'text-text-muted hover:text-text'
            }`}
          >
            <span
              className={`w-5 font-display font-bold ${i === cur ? 'text-gold-bright' : 'text-gold/70'}`}
            >
              {i + 1}
            </span>
            {c.title}
          </button>
        </span>
      ))}
    </nav>
  )

  return (
    <main className="mx-auto flex w-full max-w-[90rem] flex-col px-4 pt-(--shell-top) pb-[calc(var(--shell-bottom)+2rem)] xl:h-dvh xl:px-8 xl:pb-6">
      <title>{`${chapter.title} · Guida · Zodiax Arena`}</title>
      {variant === 'game' && <PorticoBackdrop />}
      <PageHeader
        title="Guida"
        aside={
          <span className="flex items-center gap-4">
            <span className="text-text-muted type-meta max-xl:hidden">
              {PART_LABEL[chapter.part]}
            </span>
            <SecondaryButton onClick={() => setMenu(true)} className="w-36 xl:hidden">
              Capitoli
            </SecondaryButton>
          </span>
        }
      />
      {/* Su desktop la pagina è ferma: testata, indice, titolo del capitolo e Indietro/Avanti restano;
          scorre solo la colonna del capitolo che non ci sta */}
      <div className="mt-6 grid grid-cols-[minmax(0,1fr)] gap-10 xl:min-h-0 xl:flex-1 xl:grid-cols-[16rem_minmax(0,1fr)]">
        <aside className="self-start max-xl:hidden xl:max-h-full xl:overflow-y-auto">
          {index(show)}
        </aside>

        <article
          aria-labelledby={`cap-${chapter.id}`}
          className="flex min-w-0 flex-col gap-3 xl:min-h-0"
        >
          <header className="flex flex-col gap-2">
            <p className="type-eyebrow tracking-[0.12em] text-gold uppercase">
              Capitolo {cur + 1} di {CHAPTERS.length} · {chapter.title}
            </p>
            <h2 id={`cap-${chapter.id}`} className="text-text type-h1-m xl:type-h1">
              {TITLES[chapter.id]}
            </h2>
            {LEADS[chapter.id] && (
              <p className="max-w-[68ch] text-text-soft type-body">{LEADS[chapter.id]}</p>
            )}
          </header>
          <div className="flex flex-col gap-6 xl:min-h-0 xl:flex-[0_1_auto]">
            <Chapter key={chapter.id} id={chapter.id} />
          </div>
          {/* Telefono: Indietro e Continua fermi in fondo, affiancati, sotto il pollice */}
          <footer className="max-sm:backdrop-blur-sm mt-1 flex shrink-0 flex-wrap items-center justify-between gap-3 border-t border-line-soft pt-3 max-sm:sticky max-sm:bottom-[var(--shell-bottom,0px)] max-sm:z-10 max-sm:-mx-4 max-sm:flex-nowrap max-sm:bg-bg-deep/95 max-sm:px-4 max-sm:pb-3">
            <SecondaryButton
              onClick={() => show(cur - 1)}
              disabled={cur === 0}
              className="w-44 max-sm:w-auto max-sm:min-w-0 max-sm:flex-1"
            >
              Indietro
            </SecondaryButton>
            {/* Ultimo capitolo: niente pagina "Fine", si va a giocare */}
            {last ? (
              <GoldLink
                to={variant === 'game' ? newChallengePath() : PATHS.register}
                className="w-64 max-sm:w-auto max-sm:min-w-0 max-sm:flex-[2]"
              >
                {variant === 'game' ? 'Lancia una sfida' : 'Gioca gratis'}
              </GoldLink>
            ) : (
              <GoldButton
                onClick={() => show(cur + 1)}
                className="w-64 max-sm:w-auto max-sm:min-w-0 max-sm:flex-[2]"
              >
                {CHAPTERS[cur + 1].part !== chapter.part ? 'Inizia la Parte 2' : 'Continua'}
              </GoldButton>
            )}
          </footer>
        </article>
      </div>

      {menu && (
        <Dialog sheet label="Capitoli" onClose={() => setMenu(false)} className="max-w-[26rem]">
          <div className="flex flex-col gap-4 p-6">
            <h2 className="type-h2 text-text">Capitoli</h2>
            {index((i) => {
              setMenu(false)
              show(i)
            })}
          </div>
        </Dialog>
      )}
    </main>
  )
}

/* ---------- pezzi comuni, dal design system ---------- */

/** Tessera in vetro con il contenuto già distanziato dalla cornice. */
function Tile({ title, children }: { title?: string; children: ReactNode }) {
  return (
    <TilePanel>
      <div className="flex flex-col gap-3 px-6 py-5">
        {title && <LineTitle stretch>{title}</LineTitle>}
        {children}
      </div>
    </TilePanel>
  )
}

/** Regola in evidenza: la Riga con il segno, il punto chiave in oro. */
function Rule({ children }: { children: ReactNode }) {
  return (
    <TilePanel variant="row" mark>
      <p className="py-3.5 pr-5 pl-7 text-text type-body [&_b]:text-gold-bright">{children}</p>
    </TilePanel>
  )
}

/** Pillola di scelta (come i filtri del gioco): accesa in oro quando è scelta. */
function Pill({
  on,
  onClick,
  children,
  label,
}: {
  on: boolean
  onClick: () => void
  children: ReactNode
  label?: string
}) {
  return (
    <button
      type="button"
      aria-pressed={on}
      aria-label={label}
      onClick={onClick}
      className={`inline-flex h-9 cursor-pointer items-center gap-1.5 rounded-pill border-0 px-3.5 transition-colors type-meta-strong ${
        on
          ? 'bg-surface-3/70 text-gold-bright inset-ring inset-ring-gold-bright/70'
          : 'bg-transparent text-text inset-ring inset-ring-field-border hover:inset-ring-field-border-focus'
      }`}
    >
      {children}
    </button>
  )
}

/** Etichetta tonda d'informazione (la formula dei numeri, i conteggi). */
function Chip({ children, color }: { children: ReactNode; color?: string }) {
  return (
    <span
      className="inline-flex items-center rounded-pill bg-surface-2/70 px-3 py-1 whitespace-nowrap text-text inset-ring inset-ring-line type-meta-strong"
      style={color ? { color, boxShadow: `inset 0 0 0 1px ${color}` } : undefined}
    >
      {children}
    </span>
  )
}

/** Punti chiave: il medaglione con il numero o il segno, il titolo e la spiegazione. */
function Points({ items }: { items: [string, string, string][] }) {
  return (
    <ul className="flex flex-col gap-3 pt-1">
      {items.map(([ic, b, s]) => (
        <li key={b} className="flex items-start gap-4">
          <Medallion size={40}>
            <span className="font-display text-[1.125rem] font-bold text-gold-bright">{ic}</span>
          </Medallion>
          <span className="flex flex-col gap-0.5 pt-1">
            <b className="text-text type-body-strong">{b}</b>
            <span className="text-text-soft type-meta">{s}</span>
          </span>
        </li>
      ))}
    </ul>
  )
}

function Art({
  src,
  alt,
  dead,
  hit,
  className = '',
}: {
  src: string
  alt: string
  dead?: boolean
  hit?: boolean
  className?: string
}) {
  return (
    <div
      className={`rules-card aspect-[5/7] overflow-hidden rounded-[5.5%] bg-surface shadow-[0_10px_30px_rgba(0,0,0,0.55)] ${dead ? 'rules-card--dead' : ''} ${hit ? 'rules-card--hit' : ''} ${className}`}
    >
      <img
        src={src}
        alt={alt}
        loading="lazy"
        decoding="async"
        className="block size-full object-cover"
      />
    </div>
  )
}
function Creature(props: {
  p: Planet
  s: Sign
  dead?: boolean
  hit?: boolean
  className?: string
}) {
  return (
    <Art
      src={cardArtUrl(cardCode(props.p, props.s)) ?? ''}
      alt={`${props.p} in ${props.s}`}
      dead={props.dead}
      hit={props.hit}
      className={props.className}
    />
  )
}
function Ascendant({ s, className }: { s: Sign; className?: string }) {
  return <Art src={cardArtUrl(ascCode(s)) ?? ''} alt={`Ascendente ${s}`} className={className} />
}

/**
 * Due colonne alte quanto il contenuto (Indietro/Avanti subito sotto); su desktop si fermano al
 * bordo dello schermo e ognuna scorre da sola solo se non ci sta.
 */
const twoCols =
  'grid items-start gap-8 lg:grid-cols-2 xl:min-h-0 xl:flex-[0_1_auto] xl:grid-rows-[minmax(0,1fr)] xl:items-stretch xl:[&>*]:min-h-0 xl:[&>*]:overflow-y-auto xl:[&>*]:overscroll-contain xl:[&>*]:pt-0.5 xl:[&>*]:pr-3 xl:[&>*]:pb-1 xl:[&>*]:pl-3'

function Chapter({ id }: { id: string }) {
  switch (id) {
    case 'benvenuto':
      return (
        <div className={twoCols}>
          <div className="relative flex h-44 justify-center overflow-x-clip sm:h-80">
            <Creature
              p="Luna"
              s="Pesci"
              className="absolute top-3 w-24 -translate-x-[78%] -rotate-10 sm:top-4 sm:w-44"
            />
            <Creature
              p="Giove"
              s="Sagittario"
              className="absolute top-3 w-24 translate-x-[78%] rotate-10 sm:top-4 sm:w-44"
            />
            <Creature p="Sole" s="Leone" className="absolute top-0 z-1 w-24 sm:w-44" />
          </div>
          <Points
            items={[
              ['7', 'Componi un mazzo di 7 creature', 'Una per ogni pianeta, più un Ascendente.'],
              [
                '⚔',
                'Sfida un altro giocatore',
                'Il server gioca la partita: durante lo scontro non prendi decisioni. La strategia è tutta nel mazzo.',
              ],
              ['PV', "Porta l'avversario a 0 PV", 'Ognuno parte con 10 punti vita.'],
              ['6', 'Circa 6 round a partita', 'Per raggiungere il KO.'],
            ]}
          />
        </div>
      )
    case 'carta':
      return <CardAnatomy />
    case 'mazzo':
      return <DeckBuilder />
    case 'sfida':
      return <Battle />
    case 'fine':
      return <MatchEnd />
    case 'bonus':
      return <BonusBuilder />
    case 'elementi':
      return <Elements />
    case 'fazioni':
      return <Factions />
    case 'case':
      return <Houses />
    case 'collezione':
      return <Collection />
    default:
      return null
  }
}

/* ---------- 2. leggere una carta ---------- */

function CardAnatomy() {
  const [on, setOn] = useState(0)
  const spot = HS[on]
  const z = spot.z ?? 3.2
  const fx = 1 / z
  const fy = 1 / (z * 1.4)
  const cl = (v: number) => Math.max(0, Math.min(1, v))
  const px = cl((spot.x / 100 - fx / 2) / (1 - fx)) * 100
  const py = cl((spot.y / 100 - fy / 2) / (1 - fy)) * 100
  const art = cardArtUrl(cardCode('Marte', 'Leone')) ?? ''
  return (
    <div className={twoCols}>
      <div className="flex flex-col items-center gap-5">
        <Creature
          p="Marte"
          s="Leone"
          className="w-[min(11.5rem,50vw)] sm:w-[min(20rem,78vw)] xl:w-[clamp(10rem,calc((100dvh-27rem)*0.714),18rem)]"
        />
        <div className="flex max-w-[24rem] flex-wrap justify-center gap-2">
          {HS.map((x, i) => (
            <Pill key={x.t} on={i === on} onClick={() => setOn(i)}>
              <span className="font-display text-gold-bright">{i + 1}</span>
              {x.t.split(' ')[0]}
            </Pill>
          ))}
        </div>
      </div>
      <div className="flex flex-col gap-5">
        <Tile>
          <div className="flex items-start gap-4" aria-live="polite">
            <div
              aria-hidden="true"
              className="size-24 shrink-0 rounded-thumb bg-surface bg-no-repeat inset-ring-2 inset-ring-gold-bright"
              style={{
                backgroundImage: `url('${art}')`,
                backgroundSize: `${z * 100}% auto`,
                backgroundPosition: `${px}% ${py}%`,
              }}
            />
            <div className="flex flex-col gap-2">
              <h3 className="flex items-center gap-2 type-h3 text-text">
                <Chip color="var(--za-gold-bright)">{on + 1}</Chip>
                {spot.t}
              </h3>
              <p className="text-text type-body">{spot.d}</p>
            </div>
          </div>
        </Tile>
        <Tile title="Come nascono i numeri">
          <div className="flex flex-wrap items-center gap-2 text-text-muted">
            <Chip color="var(--za-atk)">ATK 19</Chip>=<Chip>Leone 12</Chip>+<Chip>Marte 7</Chip>
          </div>
          <div className="flex flex-wrap items-center gap-2 text-text-muted">
            <Chip color="var(--za-def)">DEF 12</Chip>=<Chip>Leone 8</Chip>+<Chip>Marte 4</Chip>
          </div>
          <p className="text-text-soft type-meta">
            <b className="text-text">ATK</b> è il danno di ogni colpo.{' '}
            <b className="text-text">DEF</b> è la resistenza: i colpi la consumano e a 0 la creatura
            muore. In campo si aggiungono i bonus: li vedi nella Parte 2.
          </p>
        </Tile>
      </div>
    </div>
  )
}

/* ---------- 3. il mazzo ---------- */

function DeckBuilder() {
  const [signs, setSigns] = useState<Record<Planet, Sign>>({
    Sole: 'Leone',
    Marte: 'Leone',
    Luna: 'Pesci',
    Giove: 'Sagittario',
    Saturno: 'Capricorno',
    Mercurio: 'Bilancia',
    Venere: 'Toro',
  })
  const [asc, setAsc] = useState<Sign>('Leone')
  const [god, setGod] = useState<GodName>('Efesto')
  const [picking, setPicking] = useState<Planet | 'asc' | null>(null)

  const cnt = Object.fromEntries(ELS.map((e) => [e, 0])) as Record<Elem, number>
  PORD.forEach((p) => cnt[SB[signs[p]][2]]++)
  const bad = ELS.filter((e) => cnt[e] < 1 || cnt[e] > 3)
  const G = godOf(god)
  const badges = (s: Sign) => [
    ...(G[1] && SB[s][2] === G[1] ? [god] : []),
    ...(s === asc ? ['Ascendente'] : []),
  ]
  const slot = (
    key: string,
    card: ReactNode,
    title: string,
    sub: ReactNode,
    onClick: () => void,
    wrong = false,
  ) => (
    <button
      key={key}
      type="button"
      onClick={onClick}
      className="group flex min-w-0 cursor-pointer flex-col gap-1 border-0 bg-transparent p-0 text-center"
    >
      <span
        className={`block rounded-[5.5%] transition-transform group-hover:-translate-y-0.5 ${wrong ? 'ring-2 ring-danger' : ''}`}
      >
        {card}
      </span>
      <span className="mt-0.5 truncate font-bold text-text type-caption">{title}</span>
      <span className="min-h-[4.2em] text-text-muted type-caption">{sub}</span>
    </button>
  )

  return (
    <div className={twoCols}>
      <div className="flex flex-col gap-4">
        <div className="grid w-full grid-cols-4 gap-3 xl:max-w-[calc((100dvh-41rem)*1.43+2.25rem)]">
          {PORD.map((p) => {
            const s = signs[p]
            return slot(
              p,
              <Creature p={p} s={s} />,
              p,
              <>
                {glyph(SB[s][3])} {s}
                {badges(s).map((x) => (
                  <b key={x} className="block text-gold-bright">
                    + {x}
                  </b>
                ))}
              </>,
              () => setPicking(p),
              cnt[SB[s][2]] > 3,
            )
          })}
          {slot('asc', <Ascendant s={asc} />, 'Ascendente', `${glyph(SB[asc][3])} ${asc}`, () =>
            setPicking('asc'),
          )}
        </div>
        <div className="flex flex-wrap gap-2">
          {ELS.map((e) => (
            <Chip key={e} color={cnt[e] < 1 || cnt[e] > 3 ? 'var(--za-danger-soft)' : ELC[e]}>
              {e} {cnt[e]}
            </Chip>
          ))}
        </div>
        <p
          className={`type-body-strong ${bad.length ? 'text-danger-soft' : 'text-success'}`}
          aria-live="polite"
        >
          {bad.length
            ? 'Mazzo non valido: ' +
              bad
                .map((e) =>
                  cnt[e] < 1
                    ? `manca una carta ${di(e)}`
                    : `troppe carte ${di(e)} (${cnt[e]}, massimo 3)`,
                )
                .join('; ') +
              '.'
            : '✓ Mazzo valido: 7 pianeti, da 1 a 3 carte per elemento.'}
        </p>
      </div>
      <div className="flex flex-col gap-6">
        <Tile title="La tua Fazione">
          <p className="text-text-soft type-meta">
            Il Dio che scegli potenzia le creature del suo elemento, in tutti i tuoi mazzi.
          </p>
          <div className="flex flex-wrap gap-2">
            {GODS.map(([name, el]) => (
              <Pill key={name} on={name === god} onClick={() => setGod(name)}>
                <img
                  src={GOD_IMG[name]}
                  alt=""
                  className="-ml-2 size-6 rounded-full object-cover object-[50%_20%]"
                />
                {name}
                {el && <span style={{ color: ELC[el] }}>· {el}</span>}
              </Pill>
            ))}
          </div>
        </Tile>
        <Points
          items={[
            [
              '1',
              'Una carta per pianeta',
              'Tutti i mazzi hanno 1 Leggendaria, 2 Epiche, 2 Rare e 2 Comuni: nessuno vince solo perché ha carte più rare.',
            ],
            [
              '△',
              'Da 1 a 3 carte per elemento',
              'Fuoco, Acqua, Terra e Aria ci sono sempre tutti.',
            ],
            ['↑', 'Un Ascendente', 'Non combatte: dà +1 ATK alle carte del suo segno.'],
            ['3', 'Fino a 3 mazzi salvati', 'Quando accetti una sfida scegli quale usare.'],
          ]}
        />
      </div>

      {picking && (
        <Dialog
          sheet
          label={picking === 'asc' ? 'Scegli l’Ascendente' : `${picking}: scegli il segno`}
          onClose={() => setPicking(null)}
          className="max-w-[48rem]"
        >
          <div className="flex flex-col gap-4 p-6 xl:p-8">
            <h2 className="pr-12 type-h2 text-text">
              {picking === 'asc' ? 'Ascendente' : `${picking}: scegli il segno`}
            </h2>
            <p className="text-text-soft type-meta">
              {picking === 'asc'
                ? '+1 ATK a tutte le carte del mazzo con lo stesso segno.'
                : `${PB[picking][2]} · +${PB[picking][0]} ATK, +${PB[picking][1]} DEF`}
            </p>
            <div className="grid grid-cols-3 gap-3 sm:grid-cols-6">
              {SG.map((s) => {
                const chosen = picking === 'asc' ? asc === s : signs[picking] === s
                return (
                  <button
                    key={s}
                    type="button"
                    aria-pressed={chosen}
                    onClick={() => {
                      if (picking === 'asc') setAsc(s)
                      else setSigns({ ...signs, [picking]: s })
                      setPicking(null)
                    }}
                    className="flex cursor-pointer flex-col gap-1 border-0 bg-transparent p-0 text-center type-caption"
                  >
                    <span
                      className={`block rounded-[5.5%] ${chosen ? 'ring-3 ring-gold-bright' : ''}`}
                    >
                      {picking === 'asc' ? <Ascendant s={s} /> : <Creature p={picking} s={s} />}
                    </span>
                    <span
                      className="text-text-soft"
                      style={{ color: picking === 'asc' ? undefined : ELC[SB[s][2]] }}
                    >
                      {glyph(SB[s][3])} {s}
                    </span>
                  </button>
                )
              })}
            </div>
          </div>
        </Dialog>
      )}
    </div>
  )
}

/* ---------- 4. la sfida passo passo ---------- */

function Pips({ pv }: { pv: number }) {
  return (
    <span className="grid grid-cols-10 gap-0.5">
      {Array.from({ length: 10 }, (_, i) => (
        <i
          key={i}
          className={`h-3 rounded-[3px] transition-colors duration-500 ${i < pv ? 'bg-success' : 'bg-line opacity-60'}`}
        />
      ))}
    </span>
  )
}

function Battle() {
  const [st, setSt] = useState(0)
  // Cresce a ogni "Avanti": riavvia il colpo e il danno che sale; "Indietro" non anima
  const [hits, setHits] = useState(0)
  const [anim, setAnim] = useState(false)
  const S = STEPS[st]
  const side = (x: Fighter | null, who: 'A' | 'B') => {
    const pv = who === 'A' ? S.pvA : S.pvB
    return (
      <div className="flex min-w-0 flex-col gap-2">
        <span className="flex justify-between type-eyebrow tracking-[0.12em] text-text-muted uppercase">
          {who === 'A' ? 'Tu' : 'Avversario'} <b className="text-text tabular-nums">{pv} PV</b>
        </span>
        <Pips pv={pv} />
        <span aria-hidden="true" className="h-2" />
        {x ? (
          // Il danno compare sopra la carta, al centro, e sale sfumando (come i numeri di danno)
          <div className="relative mx-auto w-full max-w-[10rem] sm:max-w-[14rem] xl:max-w-[clamp(8rem,calc((100dvh-29rem)*0.714),14rem)]">
            <Creature key={`${hits}-${who}`} p={x.p} s={x.s} dead={x.dead} hit={anim && !!x.hit} />
            {anim && x.hit && (
              <span
                key={hits}
                className="rules-float top-[38%]! font-display text-[2rem] font-black text-danger-soft [text-shadow:0_2px_10px_rgba(0,0,0,0.9)]"
              >
                −{x.hit}
              </span>
            )}
          </div>
        ) : (
          <div className="mx-auto grid aspect-[5/7] w-full max-w-[10rem] place-items-center rounded-[5.5%] border border-dashed border-line bg-surface/60 sm:max-w-[14rem] xl:max-w-[clamp(8rem,calc((100dvh-29rem)*0.714),14rem)]">
            <span className="text-text-muted type-meta">mazzo</span>
          </div>
        )}
        <span className="min-h-[2.8em] text-center text-text-muted type-meta">
          {x && (
            <>
              <b className="block text-text">
                {x.p} in {x.s}
              </b>
              {x.dead ? 'morta' : `ATK ${x.a} · DEF ${Math.max(0, x.d)}`}
            </>
          )}
        </span>
      </div>
    )
  }
  return (
    <div className={twoCols}>
      <div className="grid grid-cols-2 gap-4">
        {side(S.A, 'A')}
        {side(S.B, 'B')}
      </div>
      <div className="flex flex-col gap-4">
        {/* Passi dello scontro: pulsanti terziari, diversi da Indietro/Avanti dei capitoli */}
        <div className="flex items-center justify-between gap-3">
          <TertiaryButton
            onClick={() => {
              setSt(Math.max(0, st - 1))
              setAnim(false)
            }}
            disabled={st === 0}
            icon="indietro"
          >
            Passo prima
          </TertiaryButton>
          <span className="text-text-muted tabular-nums type-meta max-sm:hidden">
            Passo {st + 1} di {STEPS.length}
          </span>
          <TertiaryButton
            onClick={() => {
              setSt(S.end ? 0 : st + 1)
              setHits(hits + 1)
              setAnim(true)
            }}
            icon={S.end ? undefined : 'avanti'}
          >
            {S.end ? 'Ricomincia' : 'Passo dopo'}
          </TertiaryButton>
        </div>
        <div aria-hidden="true" className="flex justify-center gap-2">
          {STEPS.map((x, i) => (
            <i
              key={x.ph}
              className={`size-1.5 rotate-45 ${i === st ? 'bg-gold-bright' : 'bg-line'}`}
            />
          ))}
        </div>
        <Tile>
          <div
            className="flex min-h-[22rem] flex-col gap-3 min-[90rem]:min-h-[19rem]"
            aria-live="polite"
          >
            <span className="type-eyebrow tracking-[0.12em] text-gold uppercase">{S.ph}</span>
            <h3 className="flex items-center gap-3 type-h3 text-text">
              {S.av && (
                <Medallion size={52} variant="avatar">
                  <img
                    src={moire}
                    alt="Le tre Moire"
                    className="size-full rounded-full object-cover"
                  />
                </Medallion>
              )}
              {S.h}
            </h3>
            <p className="text-text type-body">{S.t}</p>
            {S.calc && (
              <div className="flex flex-col gap-1 rounded-thumb bg-bg-deep/70 px-4 py-3 inset-ring inset-ring-line-soft type-meta">
                {S.calc.map(([a, b]) => (
                  <span key={a} className="flex justify-between gap-3 text-text-soft">
                    <span>{a}</span>
                    <b className="text-right text-text tabular-nums">{b}</b>
                  </span>
                ))}
              </div>
            )}
            {S.rule && <Rule>{S.rule}</Rule>}
          </div>
        </Tile>
      </div>
    </div>
  )
}

/* ---------- 5. come finisce ---------- */

function MatchEnd() {
  return (
    <div className={twoCols}>
      <div className="flex flex-col gap-5">
        <ul className="grid grid-cols-3 gap-3">
          {[
            ['KO', "Vince chi porta l'avversario a 0"],
            ['Mazzo finito', 'Un giocatore ha pescato tutte le carte'],
            ['30 round', 'Il limite massimo'],
          ].map(([b, s]) => (
            <li key={b}>
              <TilePanel variant="row" className="h-full">
                <span className="flex h-full flex-col items-center gap-1 px-3 py-4 text-center">
                  <b className="font-display text-[1.125rem] text-gold-bright">{b}</b>
                  <span className="text-text-muted type-meta">{s}</span>
                </span>
              </TilePanel>
            </li>
          ))}
        </ul>
        <div className="flex flex-col gap-3">
          <p className="text-text-soft type-body">
            Se la partita finisce senza KO, il vincitore si decide così:
          </p>
          <ol className="flex flex-col">
            {[
              ['1', 'Più PV', 'Quasi sempre basta questo'],
              ['2', 'Più creature ancora vive', 'In campo e nel mazzo'],
              ['3', 'Più DEF sulla creatura in campo', 'Senza creatura in campo conta 0'],
              ['=', 'Pareggio', 'Succede in circa 1 partita su 100'],
            ].map(([n, b, s], i) => (
              <li key={n} className="flex flex-col">
                {i > 0 && (
                  <span className="ml-4 border-l border-line-soft py-1 pl-8 text-text-muted type-caption">
                    se sono pari ↓
                  </span>
                )}
                <span className="flex items-center gap-4 py-1.5">
                  <Medallion size={32}>
                    <span className="font-display font-bold text-gold-bright">{n}</span>
                  </Medallion>
                  <span className="flex flex-col">
                    <b className="text-text type-body-strong">{b}</b>
                    <small className="text-text-muted type-meta">{s}</small>
                  </span>
                </span>
              </li>
            ))}
          </ol>
        </div>
      </div>
      <div className="flex flex-col gap-5">
        <TilePanel variant="row">
          <span className="flex items-center gap-4 py-3 pr-5 pl-5">
            <Medallion size={64} variant="avatar">
              <img src={moire} alt="Le tre Moire" className="size-full rounded-full object-cover" />
            </Medallion>
            <span className="text-text-soft type-body">
              A fine partita entrambi i giocatori possono rileggere la cronaca, round per round, nel{' '}
              <b className="text-text">Rotolo di Lachesi</b>.
            </span>
          </span>
        </TilePanel>
        <Tile>
          <div className="flex flex-col items-center gap-3 py-3 text-center">
            <Medallion size={96} variant="avatar">
              <img src={ermes} alt="Ermes" className="size-full rounded-full object-cover" />
            </Medallion>
            <h3 className="type-h2 text-text">Fine della Parte 1: sai giocare</h3>
            <p className="max-w-[52ch] text-text-soft type-body">
              La Parte 2 spiega i bonus, gli elementi, le Fazioni e le case: ti servono per
              costruire mazzi più forti.
            </p>
          </div>
        </Tile>
      </div>
    </div>
  )
}

/* ---------- 6. i bonus ---------- */

/** Un colore per fonte di bonus, nelle barre e nell'elenco (come nella pagina di Giordano). */
const KC = {
  segno: '#7FA8FF',
  pianeta: 'var(--za-el-fuoco)',
  elemento: 'var(--za-el-terra-fill)',
  fazione: 'var(--za-gold)',
  asc: '#D9B8FF',
  vant: '#FF5A8A',
  casa: '#7AF0FF',
} as const
type BonusKey = keyof typeof KC

function BonusBuilder() {
  const [p, setP] = useState<Planet>('Marte')
  const [s, setS] = useState<Sign>('Leone')
  const [house, setHouse] = useState('I')
  const [god, setGod] = useState<GodName>('Efesto')
  const [asc, setAsc] = useState(true)
  const [vs, setVs] = useState<Elem | '-'>('Terra')
  const [dice, setDice] = useState<[number, number]>([10, 10])
  const [vroll, setVroll] = useState(2)

  const e = SB[s][2]
  const aria = e === 'Aria'
  const baseA = aria ? dice[0] : SB[s][0]
  const baseD = aria ? dice[1] : SB[s][1]
  const G = godOf(god)
  const gOn = G[1] === e
  const vOn = vs !== '-' && BEATS[e] === vs
  const H = HOUSES.find((x) => x[0] === house)!
  const hon = house === 'I' || house === 'V'
  const rows: { k: BonusKey; l: string; s: string; a: number; d: number; on: boolean }[] = [
    {
      k: 'segno',
      l: `Segno ${s}`,
      s: aria ? 'tirato con i dadi' : e,
      a: baseA,
      d: baseD,
      on: true,
    },
    { k: 'pianeta', l: `Pianeta ${p}`, s: PB[p][2], a: PB[p][0], d: PB[p][1], on: true },
    {
      k: 'elemento',
      l: `Elemento ${e}`,
      s:
        e === 'Terra'
          ? '−1 al danno che subisci, se muore'
          : aria
            ? 'valori tirati coi dadi'
            : 'sempre attivo',
      a: e === 'Fuoco' ? 1 : 0,
      d: e === 'Acqua' ? 1 : 0,
      on: e === 'Fuoco' || e === 'Acqua',
    },
    {
      k: 'fazione',
      l: `Fazione ${god}`,
      s:
        god === 'Ade'
          ? 'agisce sui PV, non sulla carta'
          : gOn
            ? 'stesso elemento del Dio'
            : `solo creature ${G[1] === 'Acqua' || G[1] === 'Aria' ? "d'" : 'di '}${G[1]}`,
      a: gOn ? G[2] : 0,
      d: gOn ? G[3] : 0,
      on: gOn,
    },
    {
      k: 'asc',
      l: `Ascendente ${asc ? s : 'di un altro segno'}`,
      s: asc ? 'stesso segno della carta' : 'non dà bonus a questa carta',
      a: asc ? 1 : 0,
      d: 0,
      on: asc,
    },
    {
      k: 'vant',
      l: 'Vantaggio',
      s:
        vs === '-' ? 'nessun avversario scelto' : vOn ? `${e} batte ${vs}` : `${e} non batte ${vs}`,
      a: vOn ? 1 : 0,
      d: 0,
      on: vOn,
    },
    {
      k: 'casa',
      l: `Casa ${house} · ${H[1]}`,
      s: hon ? `${H[2]} ${H[3]}` : `${H[2]}, ${H[3]}: non cambia i valori di partenza`,
      a: house === 'V' ? vroll : 0,
      d: house === 'I' ? 2 : 0,
      on: hon,
    },
  ]
  const A = rows.reduce((t, r) => t + r.a, 0)
  const D = rows.reduce((t, r) => t + r.d, 0)
  const bar = (k: 'ATK' | 'DEF', tot: number, col: string) => (
    <div className="flex flex-col gap-1.5">
      <span className="flex items-baseline justify-between">
        <span className="type-label" style={{ color: col }}>
          {k}
        </span>
        <b className="font-display text-[1.5rem] text-text tabular-nums">{tot}</b>
      </span>
      <span
        aria-hidden="true"
        className="flex h-4 gap-0.5 overflow-hidden rounded-[6px] bg-bg-deep"
      >
        {rows
          .filter((r) => (k === 'ATK' ? r.a : r.d) > 0)
          .map((r) => (
            <i
              key={r.k}
              className="block h-full transition-[width] duration-300"
              style={{ width: `${((k === 'ATK' ? r.a : r.d) / 40) * 100}%`, background: KC[r.k] }}
            />
          ))}
      </span>
    </div>
  )
  const opt = (v: string, label = v) => ({ value: v, label })

  return (
    <div className={twoCols}>
      <div className="flex flex-col gap-5">
        {/* La carta accanto alle sue barre: si vede subito cosa cambia */}
        <div className="flex items-start gap-5">
          <div className="flex shrink-0 flex-col items-center gap-2">
            <Creature
              p={p}
              s={s}
              className="w-[min(9rem,32vw)] sm:w-[min(11rem,38vw)] xl:w-[clamp(7rem,calc((100dvh-42rem)*0.714),11rem)]"
            />
            {/* Il posto dei dadi c'è sempre: comparendo per l'Aria non sposta nulla */}
            <TertiaryButton
              onClick={() => setDice([roll(), roll()])}
              size="s"
              disabled={!aria}
              aria-hidden={!aria}
              tabIndex={aria ? undefined : -1}
              className={aria ? '' : 'invisible'}
            >
              Tira i dadi
            </TertiaryButton>
          </div>
          <div className="flex min-w-0 flex-1 flex-col gap-4 pt-1">
            {bar('ATK', A, 'var(--za-atk)')}
            {bar('DEF', D, 'var(--za-def)')}
            <p className="min-h-[2.8em] text-text-muted type-meta">
              Stampato sulla carta: {baseA + PB[p][0]} / {baseD + PB[p][1]} · In campo:{' '}
              <b className="text-atk">{A}</b> / <b className="text-def">{D}</b>
            </p>
          </div>
        </div>
        <Tile title="Prova tu">
          <div className="grid gap-3 sm:grid-cols-2">
            <SelectField
              variant="filter"
              label="Pianeta"
              placeholder="Pianeta"
              options={PORD.map((x) => opt(x, `${glyph(PB[x][3])} ${x}`))}
              value={p}
              onValueChange={(v) => setP(v as Planet)}
            />
            <SelectField
              variant="filter"
              label="Segno"
              placeholder="Segno"
              options={SG.map((x) => opt(x, `${glyph(SB[x][3])} ${x}`))}
              value={s}
              onValueChange={(v) => {
                setS(v as Sign)
                if (isAria(v as Sign)) setDice([roll(), roll()])
              }}
            />
            <SelectField
              variant="filter"
              label="Casa"
              placeholder="Casa"
              options={HOUSES.map((x) => opt(x[0], `${x[0]} · ${x[1]}`))}
              value={house}
              onValueChange={(v) => {
                setHouse(v)
                if (v === 'V') setVroll(Math.floor(Math.random() * 4))
              }}
            />
            <SelectField
              variant="filter"
              label="Fazione"
              placeholder="Fazione"
              options={GODS.map(([n]) => opt(n))}
              value={god}
              onValueChange={(v) => setGod(v as GodName)}
            />
            <SelectField
              variant="filter"
              label="Contro"
              placeholder="Nessuno"
              options={[opt('-', 'Nessuno'), ...ELS.map((x) => opt(x))]}
              value={vs}
              onValueChange={(v) => setVs(v as Elem | '-')}
            />
            <Switch checked={asc} onChange={setAsc}>
              Ascendente dello stesso segno
            </Switch>
          </div>
        </Tile>
      </div>
      <ul className="flex flex-col">
        {rows.map((r) => (
          <li
            key={r.k}
            className={`grid h-[4.25rem] grid-cols-[0.75rem_minmax(0,1fr)_auto] items-center gap-3 border-t border-line-soft py-2 first:border-t-0 ${r.on ? '' : 'opacity-45'}`}
          >
            <span
              aria-hidden="true"
              className="size-3 rotate-45 rounded-[2px]"
              style={{ background: KC[r.k] }}
            />
            <span className="flex flex-col">
              <span className="text-text type-body">{r.l}</span>
              <small className="line-clamp-2 text-text-muted type-meta" title={r.s}>
                {r.s}
              </small>
            </span>
            <span className="text-right tabular-nums type-meta-strong">
              {r.a > 0 && <span className="text-atk">+{r.a} ATK</span>}
              {r.a > 0 && r.d > 0 && ' '}
              {r.d > 0 && <span className="text-def">+{r.d} DEF</span>}
              {!r.a && !r.d && <span className="text-text-muted">—</span>}
            </span>
          </li>
        ))}
        <li className="pt-2 text-text-muted type-meta">
          Ogni colore è un bonus: le barre accanto alla carta li sommano.
        </li>
      </ul>
    </div>
  )
}

/* ---------- 7. elementi ---------- */

function Elements() {
  const strong = (t: string) => <b className="text-text">{t}</b>
  const els: [Elem, string, string[], ReactNode][] = [
    ['Fuoco', 'var(--za-el-fuoco-fill)', ['♈', '♌', '♐'], <>{strong('+1 ATK')}. Aggressivo.</>],
    ['Acqua', 'var(--za-el-acqua-fill)', ['♋', '♏', '♓'], <>{strong('+1 DEF')}. Resistente.</>],
    [
      'Terra',
      'var(--za-el-terra-fill)',
      ['♉', '♍', '♑'],
      <>Quando muore, il danno ai tuoi PV cala di {strong('1')}. Tenace.</>,
    ],
    [
      'Aria',
      'var(--za-el-aria-fill)',
      ['♊', '♎', '♒'],
      <>ATK e DEF {strong('tirati coi dadi')} quando entra: da 4 a 16. Imprevedibile.</>,
    ],
  ]
  const node = (el: Elem, cx: number, cy: number) => {
    const fill = els.find((x) => x[0] === el)![1]
    return (
      <g key={el}>
        <circle
          cx={cx}
          cy={cy}
          r="34"
          fill={fill}
          fillOpacity="0.2"
          stroke={fill}
          strokeWidth="1.5"
        />
        <text x={cx} y={cy + 6} fill="var(--za-text)">
          {el}
        </text>
      </g>
    )
  }
  return (
    <div className={twoCols}>
      <div className="flex flex-col gap-2">
        <svg
          className="mx-auto block w-full max-w-[17rem] sm:max-w-[24rem]"
          viewBox="0 0 360 300"
          aria-labelledby="ciclo-elementi"
        >
          <title id="ciclo-elementi">
            Acqua batte Fuoco, Fuoco batte Terra, Terra batte Aria, Aria batte Acqua
          </title>
          <defs>
            <marker
              id="ciclo-freccia"
              viewBox="0 0 10 10"
              refX="9"
              refY="5"
              markerWidth="7"
              markerHeight="7"
              orient="auto-start-reverse"
            >
              <path d="M0 0L10 5L0 10z" fill="var(--za-gold)" />
            </marker>
          </defs>
          <g fill="none" stroke="var(--za-gold)" strokeOpacity="0.7" strokeWidth="1.5">
            <path d="M212 62 Q280 80 290 126" markerEnd="url(#ciclo-freccia)" />
            <path d="M290 178 Q280 222 212 240" markerEnd="url(#ciclo-freccia)" />
            <path d="M148 240 Q80 222 70 178" markerEnd="url(#ciclo-freccia)" />
            <path d="M70 126 Q80 80 148 62" markerEnd="url(#ciclo-freccia)" />
          </g>
          <g fontFamily="var(--za-font-body)" fontSize="12" fill="var(--za-text-muted)">
            <text x="272" y="78">
              spegne
            </text>
            <text x="272" y="236">
              brucia
            </text>
            <text x="48" y="236" textAnchor="end" dx="12">
              ferma
            </text>
            <text x="56" y="78" textAnchor="end" dx="8">
              solleva
            </text>
          </g>
          <g fontFamily="var(--za-font-display)" fontWeight="700" fontSize="17" textAnchor="middle">
            {node('Acqua', 180, 50)}
            {node('Fuoco', 300, 152)}
            {node('Terra', 180, 252)}
            {node('Aria', 60, 152)}
          </g>
          <text
            x="180"
            y="148"
            textAnchor="middle"
            fontFamily="var(--za-font-body)"
            fontSize="14"
            fontWeight="800"
            fill="var(--za-gold-bright)"
          >
            +1 ATK
          </text>
          <text
            x="180"
            y="166"
            textAnchor="middle"
            fontFamily="var(--za-font-body)"
            fontSize="11"
            fill="var(--za-text-muted)"
          >
            a chi è in vantaggio
          </text>
        </svg>
        <p className="text-center text-text-muted type-meta">
          Fuoco e Aria, Acqua e Terra sono neutri tra loro.
        </p>
      </div>
      <div className="flex flex-col gap-4">
        <p className="text-text-soft type-body">
          Ogni elemento ha anche un&apos;abilità sempre attiva:
        </p>
        <ul className="grid gap-3 sm:grid-cols-2">
          {els.map(([el, , glyphs, text]) => (
            <li key={el}>
              <TilePanel variant="row" className="h-full">
                <span className="flex h-full flex-col gap-1 py-3 pr-4 pl-5">
                  <b className="font-display text-[1.125rem]" style={{ color: ELC[el] }}>
                    {el}
                  </b>
                  <span className="font-symbol tracking-[0.2em] text-gold type-body">
                    {glyphs.map(glyph).join(' ')}
                  </span>
                  <span className="text-text-soft type-meta">{text}</span>
                </span>
              </TilePanel>
            </li>
          ))}
        </ul>
      </div>
    </div>
  )
}

/* ---------- 8. fazioni ---------- */

function Factions() {
  const [sel, setSel] = useState<GodName>('Efesto')
  const G = godOf(sel)
  return (
    <div className={twoCols}>
      <div className="grid grid-cols-3 gap-3 xl:grid-cols-5 xl:gap-2">
        {GODS.map(([name]) => (
          <button
            key={name}
            type="button"
            aria-pressed={name === sel}
            onClick={() => setSel(name)}
            className="flex cursor-pointer flex-col gap-1.5 border-0 bg-transparent p-0"
          >
            <span
              className={`block rounded-[5.5%] transition-opacity ${name === sel ? 'ring-3 ring-gold-bright' : 'opacity-75 hover:opacity-100'}`}
            >
              <Art src={GOD_IMG[name]} alt="" />
            </span>
            <span
              className={`text-center type-meta-strong ${name === sel ? 'text-gold-bright' : 'text-text-soft'}`}
            >
              {name}
            </span>
          </button>
        ))}
      </div>
      <div className="flex flex-col gap-5">
        <Tile>
          <div className="flex min-h-[8rem] flex-col gap-2" aria-live="polite">
            <h3 className="type-h2 text-text">
              {G[0]}
              {G[1] ? (
                <>
                  {' · '}
                  <span style={{ color: ELC[G[1]] }}>{G[1]}</span>
                </>
              ) : (
                ' · nessun elemento'
              )}
            </h3>
            <p className="text-text type-body">{G[4]}.</p>
            <p className="text-text-muted type-meta">
              {G[0] === 'Ade'
                ? "Ade regna sui morti: è l'unico Dio che agisce sui PV. Arriva con la fase 2."
                : `Conviene avere nel mazzo qualche carta ${G[1] === 'Acqua' || G[1] === 'Aria' ? "d'" : 'di '}${G[1]}, ma non è obbligatorio.`}
            </p>
          </div>
        </Tile>
        <Rule>
          Scegli la Fazione alla registrazione: il portale ti propone quella dell&apos;elemento del
          tuo segno. Puoi cambiarla <b>una volta per ciclo lunare</b>, nei 3 giorni che iniziano con
          la luna piena.
        </Rule>
      </div>
    </div>
  )
}

/* ---------- 9. case ---------- */

function Houses() {
  // Le sei corsie in due colonne: in campo (ingresso, primo round, primo colpo), poi il resto
  const lane = (lanes: typeof LANES) => (
    <ol className="flex flex-col gap-4">
      {lanes.map(([k, t]) => (
        <li key={k} className="flex flex-col gap-2">
          <h3 className="flex items-center gap-2 type-eyebrow tracking-[0.12em] text-text-muted uppercase">
            <span aria-hidden="true" className="size-2 rotate-45 border border-gold-bright" />
            {t}
          </h3>
          <TilePanel variant="row">
            <ul className="flex flex-col py-1 pr-5 pl-5">
              {HOUSES.filter((H) => H[4] === k).map((H) => (
                <li
                  key={H[0]}
                  className="flex items-center gap-3 border-t border-line-soft py-2.5 first:border-t-0"
                >
                  <span className="w-9 shrink-0 text-center font-display text-[1.125rem] font-bold text-gold-bright">
                    {H[0]}
                  </span>
                  <span className="min-w-0 text-text-soft type-meta">
                    <b className="text-text type-body-strong">
                      {H[1]}
                      {H[0] === 'I' ? ' · al lancio' : ''}
                    </b>{' '}
                    · {H[2]}
                    {k === 'game' ? ` (${H[3]})` : ''}
                  </span>
                </li>
              ))}
            </ul>
          </TilePanel>
        </li>
      ))}
    </ol>
  )
  return (
    <div className={twoCols}>
      <div className="flex flex-col">{lane(LANES.slice(0, 3))}</div>
      <div className="flex flex-col gap-4">
        {lane(LANES.slice(3))}
        <p className="text-text-muted type-meta">
          Nello stesso mazzo puoi mescolare carte di case diverse. Le case valgono più o meno lo
          stesso: le nuove danno più scelte, non carte più forti.
        </p>
      </div>
    </div>
  )
}

/* ---------- 10. collezione ---------- */

function Collection() {
  const first: [Planet, Sign][] = [
    ['Sole', 'Leone'],
    ['Marte', 'Toro'],
    ['Luna', 'Pesci'],
    ['Giove', 'Gemelli'],
    ['Saturno', 'Capricorno'],
    ['Mercurio', 'Sagittario'],
    ['Venere', 'Scorpione'],
  ]
  const packs: [string, number, string][] = [
    ['Costellazione', 100, '5 carte della Casa I'],
    ['Nuova Casa', 200, "8 carte dell'ultima casa uscita"],
    ['Zenit', 300, '10 carte della Casa I, più rare'],
    ['Archivio Celeste', 400, '20 carte di una casa precedente'],
    ['Luna Piena', 600, '12 carte, con un Ascendente garantito'],
  ]
  const credits: [string, string][] = [
    ['Sfida giocata / vinta (prime 5 del giorno)', '2 / 5'],
    ['3 missioni giornaliere', '5 ciascuna'],
    ['3 missioni settimanali', '25 ciascuna'],
    ['Sfida speciale settimanale', '30'],
    ['Evento mensile', '100'],
  ]
  return (
    <div className={twoCols}>
      <div className="flex flex-col gap-3">
        <Tile title="Il tuo primo cielo">
          <p className="text-text-soft type-meta">
            Alla registrazione inserisci la data di nascita e ricevi 7 creature e un Ascendente: il
            Sole è nel tuo segno ed è già un mazzo valido. In più, 300 crediti per 3 pacchetti.
          </p>
          <div className="grid grid-cols-8 gap-2">
            {first.map(([p, s]) => (
              <div key={p} className="flex min-w-0 flex-col gap-1 text-center">
                <Creature p={p} s={s} />
              </div>
            ))}
            <div className="flex min-w-0 flex-col gap-1 text-center">
              <Ascendant s="Toro" />
            </div>
          </div>
        </Tile>
        <Tile title="Crediti: circa 50 al giorno">
          <dl className="grid gap-x-6 sm:grid-cols-2">
            {credits.map(([k, v]) => (
              <div
                key={k}
                className="flex justify-between gap-4 border-t border-line-soft py-1 max-sm:first:border-t-0 sm:[&:nth-child(-n+2)]:border-t-0"
              >
                <dt className="text-text-soft type-meta">{k}</dt>
                <dd className="text-gold-bright tabular-nums type-meta-strong">{v}</dd>
              </div>
            ))}
          </dl>
        </Tile>
        <Rule>
          <b>Scambi</b> · Proponi a chiunque uno scambio di sole carte, da 1 a 5 per parte (per
          esempio 1 contro 3). Avviene solo se l&apos;altro accetta. Il Sole e l&apos;Ascendente del
          primo cielo non si scambiano.
        </Rule>
      </div>
      <div className="flex flex-col gap-3">
        <Tile title="I pacchetti">
          <ul className="flex flex-col">
            {packs.map(([n, price, t]) => (
              <li
                key={n}
                className="flex items-center justify-between gap-4 border-t border-line-soft py-2 first:border-t-0"
              >
                <span className="flex flex-col">
                  <b className="text-text type-body-strong">{n}</b>
                  <span className="text-text-muted type-meta">{t}</span>
                </span>
                <CreditAmount amount={price} size="s" label={false} tone="gold" />
              </li>
            ))}
          </ul>
        </Tile>
        <Rule>
          Ogni pacchetto ha almeno uno slot <b>Stella</b>, che può contenere le carte più rare. Se
          per 9 Stelle di fila non esce una Leggendaria, la decima la garantisce. I doppioni
          diventano crediti: Comune 5, Rara 10, Epica 25, Leggendaria 60, Ascendente 100.
        </Rule>
      </div>
    </div>
  )
}
