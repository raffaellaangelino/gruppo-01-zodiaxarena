import { lazy, Suspense, useState } from 'react'
import { Link } from 'react-router'
import { PATHS } from '@/app/paths'
import { PAGE_DESCRIPTIONS } from '@/app/pageDescriptions'
import { PageMeta } from '@/app/seo'
import ermes from '@/assets/landing/ermes.webp'
import arenaArt from '@/assets/landing/landing-arena.webp'
import imgAde from '@/assets/landing/zl-30c692b6.webp'
import heroCard1 from '@/assets/landing/zl-8797e94f.webp'
import heroCard2 from '@/assets/landing/zl-01a45d53.webp'
import heroCard3 from '@/assets/landing/zl-a78c52b3.webp'
import heroCard4 from '@/assets/landing/zl-2706f111.webp'
import heroCard5 from '@/assets/landing/zl-cec60a62.webp'
import mobileCard1 from '@/assets/landing/zl-9228ca45.webp'
import mobileCard2 from '@/assets/landing/zl-7ade512e.webp'
import mobileCard3 from '@/assets/landing/zl-e30988c2.webp'
import pack from '@/assets/landing/zl-1ecab3b9.webp'
import packOut1 from '@/assets/landing/zl-ee82eb91.webp'
import packOut2 from '@/assets/landing/zl-9db65f6e.webp'
import packOut3 from '@/assets/landing/zl-9d2cdb58.webp'
import packOut4 from '@/assets/landing/zl-af0be63b.webp'
import packOut5 from '@/assets/landing/zl-90e2ee7f.webp'
import godDemetra from '@/assets/landing/zl-65c66c7f.webp'
import godEfesto from '@/assets/landing/zl-992dac6d.webp'
import godEra from '@/assets/landing/zl-78812499.webp'
import godPoseidone from '@/assets/landing/zl-19bc637f.webp'
import sunLeoBig from '@/assets/landing/zl-679a97da.webp'
import sunLeo from '@/assets/landing/zl-5e70ef72.webp'
import moonPiscesBig from '@/assets/landing/zl-6ef8f254.webp'
import moonPisces from '@/assets/landing/zl-bd72fe3c.webp'
import mercuryLibraBig from '@/assets/landing/zl-ce258cfd.webp'
import mercuryLibra from '@/assets/landing/zl-65e3bb9d.webp'
import venusTaurusBig from '@/assets/landing/zl-ebd9c0d2.webp'
import venusTaurus from '@/assets/landing/zl-d1a76f52.webp'
import marsAriesBig from '@/assets/landing/zl-80af44da.webp'
import marsAries from '@/assets/landing/zl-21f7b611.webp'
import jupiterSagBig from '@/assets/landing/zl-f365005d.webp'
import jupiterSag from '@/assets/landing/zl-d9ca702f.webp'
import saturnCapBig from '@/assets/landing/zl-5aa2d302.webp'
import saturnCap from '@/assets/landing/zl-de96d4b2.webp'
import ascLeoBig from '@/assets/landing/zl-7c7c57be.webp'
import ascLeo from '@/assets/landing/zl-bac73fd5.webp'
import { CARD_BACK } from '@/components/game/cardBack'
import { GodStage } from '@/components/game/GodStage'
import { Reveal } from '@/components/layout/Reveal'
import { TilePanel } from '@/components/panels/TilePanel'
import { GoldLink } from '@/components/ui/GoldButton'
import { Icon } from '@/components/ui/Icon'
import { Medallion } from '@/components/ui/Medallion'
import type { Element } from '@/domain/game'
import { useMediaQuery } from '@/hooks/useMediaQuery'
import { PublicBar } from '@/features/landing/components/PublicBar'
import { LegalFooter } from '@/features/legal/components/LegalFooter'
import '@/features/landing/landing.css'

const CardInspector = lazy(() =>
  import('@/components/game/CardInspector').then((module) => ({ default: module.CardInspector })),
)

/** Le otto carte della griglia: miniatura e versione grande per l'ispettore. */
const DECK = [
  { thumb: sunLeo, src: sunLeoBig, alt: 'Sole in Leone' },
  { thumb: moonPisces, src: moonPiscesBig, alt: 'Luna in Pesci' },
  { thumb: mercuryLibra, src: mercuryLibraBig, alt: 'Mercurio in Bilancia' },
  { thumb: venusTaurus, src: venusTaurusBig, alt: 'Venere in Toro' },
  { thumb: marsAries, src: marsAriesBig, alt: 'Marte in Ariete' },
  { thumb: jupiterSag, src: jupiterSagBig, alt: 'Giove in Sagittario' },
  { thumb: saturnCap, src: saturnCapBig, alt: 'Saturno in Capricorno' },
  { thumb: ascLeo, src: ascLeoBig, alt: 'Ascendente Leone' },
]

const GODS: { figure: string; element: Element; name: string; epithet: string }[] = [
  { figure: godEfesto, element: 'FIRE', name: 'Efesto', epithet: 'Signore della Fucina · Fuoco' },
  {
    figure: godPoseidone,
    element: 'WATER',
    name: 'Poseidone',
    epithet: 'Signore della Marea · Acqua',
  },
  {
    figure: godDemetra,
    element: 'EARTH',
    name: 'Demetra',
    epithet: 'Signora del Raccolto · Terra',
  },
  { figure: godEra, element: 'AIR', name: 'Era', epithet: "Regina dell'Olimpo · Aria" },
]

const STEPS = [
  {
    n: 'I',
    title: 'Componi il cielo',
    text: 'Sette pianeti, un Ascendente e un Dio. Combina gli elementi e gli effetti per potenziare il tuo mazzo.',
  },
  {
    n: 'II',
    title: 'Lancia la sfida',
    text: 'Sfida un amico o un avversario, attendi la conferma e scendi in campo per la battaglia.',
  },
  {
    n: 'III',
    title: 'Lascia fare alle Moire',
    text: 'Mescolano i mazzi, giocano la partita e te la raccontano round per round. Tu puoi solo prendertela con il destino.',
  },
]

/** Stelline che brillano sull'apertura: posizione, misura, durata, ritardo. */
const STARS: [string, string, number, number, number, boolean][] = [
  ['12%', '20%', 7, 4.5, 0.4, false],
  ['31%', '14%', 5, 6.2, 1.9, false],
  ['44%', '24%', 9, 5.1, 2.7, true],
  ['58%', '16%', 6, 3.9, 0.9, false],
  ['66%', '38%', 5, 6.8, 3.3, false],
  ['78%', '18%', 8, 4.8, 1.2, true],
  ['90%', '30%', 6, 5.6, 4.1, false],
  ['95%', '58%', 5, 3.6, 2.2, false],
  ['39%', '62%', 7, 5.9, 0.1, false],
  ['6%', '70%', 5, 4.2, 3.6, false],
]

/** Le carte che fluttuano accanto al trono (desktop). */
const HERO_FAN: [string, number, number, number, number][] = [
  [heroCard1, 0, 78, -16, -1],
  [heroCard2, 66, 40, -8, -3.2],
  [heroCard3, 134, 22, 0, -5.1],
  [heroCard4, 202, 40, 8, -2.1],
  [heroCard5, 268, 78, 16, -4.3],
]

const SPARK = 'M4 0 L5.2 2.8 L8 4 L5.2 5.2 L4 8 L2.8 5.2 L0 4 L2.8 2.8 Z'

/** Titolo di sezione e il suo testo, come nelle altre pagine del gioco. */
function SectionTitle({
  title,
  text,
  align = 'center',
}: {
  title: string
  text?: string
  align?: 'center' | 'left'
}) {
  return (
    <Reveal
      className={`flex flex-col gap-3 ${align === 'center' ? 'items-center text-center' : 'items-start'}`}
    >
      <h2 className="text-text type-h1-m xl:type-h1">{title}</h2>
      {text && <p className="max-w-[40rem] text-text-soft type-lore">{text}</p>}
    </Reveal>
  )
}

/** Il doppio filo d'oro che apre una sezione importante (lo stesso della barra e del piede). */
function GoldEdge() {
  return (
    <>
      <span
        aria-hidden="true"
        className="absolute inset-x-8 top-0 h-0.5 bg-(image:--za-edge-gold-h)"
      />
      <span aria-hidden="true" className="absolute inset-x-14 top-1.5 h-px bg-edge-thin" />
    </>
  )
}

/**
 * Landing (`/` per chi non ha fatto l'accesso): la pagina di Giordano (`index.html` su `main`)
 * con i suoi contenuti, le sue immagini e le sue animazioni, costruita con il design system del
 * gioco: barra pubblica e piede comuni, colori dai token, pulsanti oro, Tessere e Righe, Medaglioni.
 * Le carte della griglia si aprono nell'ispettore (inclinazione, dorso, scorrimento tra le carte).
 */
export function LandingPage() {
  const [inspect, setInspect] = useState(-1)
  const compactHero = useMediaQuery('(width <= 54rem)')

  const scrollTo = (id: string) => {
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    document.getElementById(id)?.scrollIntoView({ behavior: reduced ? 'auto' : 'smooth' })
  }

  return (
    <div className="public-shell min-h-dvh bg-bg text-text">
      <title>Zodiax Arena · Gioca con il tuo segno</title>
      <PageMeta description={PAGE_DESCRIPTIONS.landing} />
      <a
        href="#contenuto"
        className="sr-only z-50 rounded-control bg-surface-2 px-4 py-2 text-text focus:not-sr-only focus:fixed focus:top-20 focus:left-4"
      >
        Vai al contenuto
      </a>
      <PublicBar />

      <main id="contenuto">
        {/* ---------- Apertura: tutto lo schermo ---------- */}
        <section
          id="top"
          aria-label="Apertura"
          className="relative flex min-h-svh flex-wrap items-center overflow-hidden px-5 pt-[calc(var(--shell-top)+2rem)] pb-56 max-[54rem]:justify-center max-[54rem]:pb-20 xl:px-19"
        >
          <div aria-hidden="true" className="zl-bg zl-drift absolute -inset-5" />
          <div
            aria-hidden="true"
            className="absolute inset-0 bg-[image:var(--za-scene-veil-home),linear-gradient(0deg,var(--za-bg)_0%,color-mix(in_srgb,var(--za-bg)_60%,transparent)_12%,transparent_30%)]"
          />

          {/* Cerchi dello zodiaco che ruotano dietro il trono, con il bagliore */}
          <div
            aria-hidden="true"
            className="pointer-events-none absolute top-[46%] left-1/2 z-1 size-0"
          >
            <div className="zl-glow absolute -top-82.5 -left-82.5 size-165 rounded-full bg-[radial-gradient(circle,rgba(255,231,160,0.34)_0%,rgba(255,214,107,0.12)_38%,transparent_68%)]" />
            <svg
              className="zl-spin absolute -top-95 -left-95 overflow-visible"
              width="760"
              height="760"
              viewBox="-380 -380 760 760"
            >
              <circle r="372" fill="none" stroke="var(--za-gold-bright)" strokeOpacity="0.5" />
              <circle
                r="356"
                fill="none"
                stroke="var(--za-gold-bright)"
                strokeOpacity="0.28"
                strokeDasharray="2 10"
              />
              <g stroke="var(--za-nav-ink-active)" strokeOpacity="0.75" strokeWidth="1.5">
                {Array.from({ length: 12 }, (_, i) => {
                  const a = (i * Math.PI) / 6
                  return (
                    <line
                      key={i}
                      x1={Math.sin(a) * 372}
                      y1={-Math.cos(a) * 372}
                      x2={Math.sin(a) * 348}
                      y2={-Math.cos(a) * 348}
                    />
                  )
                })}
              </g>
            </svg>
            <svg
              className="zl-spin-rev absolute -top-70 -left-70 overflow-visible"
              width="560"
              height="560"
              viewBox="-280 -280 560 560"
            >
              <circle
                r="274"
                fill="none"
                stroke="var(--za-gold-bright)"
                strokeOpacity="0.32"
                strokeDasharray="1 7"
              />
              <g fill="var(--za-gold)">
                {[
                  [0, -274, 5],
                  [214, -171, 3.5],
                  [267, 61, 4.5],
                  [119, 247, 3],
                  [-119, 247, 4],
                  [-267, 61, 3],
                  [-214, -171, 4],
                ].map(([cx, cy, r]) => (
                  <circle key={`${cx}${cy}`} cx={cx} cy={cy} r={r} />
                ))}
              </g>
            </svg>
          </div>
          <div aria-hidden="true" className="pointer-events-none absolute inset-0 z-1">
            {STARS.map(([left, top, size, dur, delay, gold]) => (
              <svg
                key={left + top}
                className="zl-tw absolute"
                width={size}
                height={size}
                viewBox="0 0 8 8"
                style={{ left, top, animationDuration: `${dur}s`, animationDelay: `${delay}s` }}
              >
                <path d={SPARK} fill={gold ? 'var(--za-nav-ink-active)' : 'var(--za-text)'} />
              </svg>
            ))}
          </div>

          <div className="relative z-3 flex max-w-140 flex-col gap-4.5 max-[54rem]:items-center max-[54rem]:text-center">
            <h1 className="text-text uppercase text-shadow-hero type-display-m xl:type-display">
              Gioca con il tuo segno
            </h1>
            <p
              className="zl-rise font-display text-[clamp(1.125rem,1.9vw,1.5rem)] font-semibold tracking-[0.04em] text-gold-bright text-shadow-scene max-[54rem]:hidden"
              style={{ animationDelay: '.45s' }}
            >
              Il destino fa il resto.
            </p>
            <p
              className="zl-rise max-w-125 text-text text-shadow-scene type-lore max-[54rem]:hidden"
              style={{ animationDelay: '.6s' }}
            >
              Il gioco di carte collezionabili che mischia{' '}
              <b className="text-gold-bright">astrologia</b> e{' '}
              <b className="text-gold-bright">mitologia greca</b>.<br />
              Quattro dèi si contendono il trono di Zeus e cercano Astromanti con cui combattere:
              scegli il tuo, componi il tuo cielo e&nbsp;sfida il destino.
            </p>
          </div>

          {compactHero ? (
            <div aria-hidden="true" className="relative z-3 mt-6 h-67 w-full">
              {[
                [CARD_BACK, 'translate(6px,-2px) rotate(4deg)'],
                [CARD_BACK, 'translate(3px,-6px) rotate(2deg)'],
                [CARD_BACK, 'translate(0,-10px)'],
                [mobileCard1, 'translate(-74px,-34px) rotate(-14deg)'],
                [mobileCard2, 'translate(74px,-34px) rotate(14deg)'],
              ].map(([src, t], i) => (
                <img
                  key={i}
                  src={src}
                  alt=""
                  decoding="async"
                  fetchPriority={src === mobileCard1 ? 'high' : undefined}
                  className="absolute bottom-0 left-1/2 -ml-14.75 w-29.5 origin-bottom rounded-[7px] drop-shadow-[0_10px_14px_rgba(0,0,0,0.55)]"
                  style={{ transform: t }}
                />
              ))}
              <img
                src={mobileCard3}
                alt=""
                fetchPriority="high"
                className="absolute bottom-0 left-1/2 -ml-16.5 w-33 rounded-[7px] drop-shadow-[0_10px_14px_rgba(0,0,0,0.55)]"
                style={{ transform: 'translate(0,-58px)' }}
              />
            </div>
          ) : (
            <div
              aria-hidden="true"
              className="pointer-events-none absolute top-1/2 right-[5%] z-3 -mt-37.5 h-85 w-100"
            >
              {HERO_FAN.map(([src, left, top, rot, delay]) => (
                <div
                  key={left}
                  className="zl-float absolute"
                  style={{ left, top, animationDelay: `${delay}s` }}
                >
                  <img
                    src={src}
                    alt=""
                    decoding="async"
                    fetchPriority={src === heroCard1 ? 'high' : undefined}
                    className="block w-33 drop-shadow-[0_12px_18px_rgba(0,0,0,0.6)]"
                    style={{ transform: `rotate(${rot}deg)` }}
                  />
                </div>
              ))}
            </div>
          )}

          <div className="absolute inset-x-0 bottom-18.5 z-4 flex flex-col items-center gap-3 text-center max-[54rem]:relative max-[54rem]:bottom-auto max-[54rem]:mt-8 max-[54rem]:w-full">
            <GoldLink
              hero
              size="l"
              to={PATHS.register}
              className="max-w-[calc(100vw-2rem)] min-w-75 max-sm:min-w-0 max-sm:px-6 max-sm:tracking-[0.1em]"
            >
              Prendi il tuo Sole
            </GoldLink>
            <p className="text-text-soft text-shadow-scene type-meta-strong">
              <span className="max-[54rem]:hidden">
                <b className="text-text">Gratis: il Sole del tuo segno e altre 7 carte.</b>
                <br />
                Più 300 crediti per aprire i primi pacchetti.
              </span>
              <b className="hidden text-text max-[54rem]:inline">
                Gratis: il tuo Sole, 7 carte e 300 crediti.
              </b>
            </p>
          </div>

          <button
            type="button"
            onClick={() => scrollTo('gratis')}
            aria-label="Scopri il gioco"
            className="zl-bob absolute bottom-2.5 left-1/2 z-4 -ml-5.5 flex size-11 cursor-pointer items-center justify-center rounded-full border-0 bg-transparent text-gold-bright"
          >
            <Icon name="espandi" size={24} />
          </button>
        </section>

        {/* ---------- Gratis, sul serio ---------- */}
        <section
          id="gratis"
          aria-label="Gratis"
          className="relative scroll-mt-(--shell-top) bg-bg px-5 pt-18 pb-14 xl:px-8"
        >
          <span
            aria-hidden="true"
            className="absolute inset-x-8 top-0 h-px bg-(image:--za-edge-gold-h) opacity-70"
          />
          <div className="mx-auto grid max-w-295 grid-cols-[repeat(auto-fit,minmax(min(20rem,100%),1fr))] items-center gap-x-14 gap-y-2">
            <div className="flex flex-col gap-4 max-sm:items-center max-sm:text-center">
              <SectionTitle
                align="left"
                title="Gratis, sul serio."
                text="Niente paga per vincere: i pacchetti si aprono con i crediti, e i crediti si guadagnano giocando. Qui il portafoglio non sposta nemmeno una stella."
              />
              <Reveal delay={150} className="mt-2 w-full max-w-130">
                <TilePanel variant="row" mark>
                  <div className="flex items-start gap-4 py-4 pr-5 pl-7 text-left">
                    <Medallion size={52}>
                      <Icon name="scambi" size={24} className="text-gold-bright" />
                    </Medallion>
                    <div className="flex flex-col gap-1">
                      <h3 className="type-h3 text-gold-bright">Scambia le carte</h3>
                      <p className="text-text-soft type-body">
                        Ti manca un pianeta? Trattate, scambiate e restate amici, se ci riuscite.
                      </p>
                    </div>
                  </div>
                </TilePanel>
              </Reveal>
            </div>
            {/* Il pacchetto da cui escono le carte a ventaglio */}
            <div
              aria-hidden="true"
              className="relative mx-auto h-155 w-full max-w-140 max-sm:-mt-47 max-sm:origin-bottom max-sm:scale-64"
            >
              {[packOut1, packOut2, packOut3, packOut4, packOut5].map((src, i) => (
                <div
                  key={src}
                  className={`zl-o${i + 1} absolute bottom-47.5 left-1/2 z-1 -ml-16.5 w-33`}
                >
                  <img
                    loading="lazy"
                    decoding="async"
                    src={src}
                    alt=""
                    className="block w-33 drop-shadow-[0_12px_18px_rgba(0,0,0,0.6)]"
                  />
                </div>
              ))}
              <div
                className="zl-float absolute bottom-0 left-1/2 z-2 -ml-29.5 w-59"
                style={{ animationDuration: '6s' }}
              >
                <img
                  loading="lazy"
                  decoding="async"
                  src={pack}
                  alt=""
                  className="block w-59 drop-shadow-[0_18px_28px_rgba(0,0,0,0.65)]"
                />
              </div>
            </div>
          </div>
        </section>

        {/* ---------- Il tuo segno, le tue carte: le carte si ispezionano ---------- */}
        <section
          id="cielo"
          aria-label="Il tuo segno, le tue carte"
          className="relative scroll-mt-(--shell-top) bg-bg px-4 py-18 xl:px-8"
        >
          <div className="mx-auto flex max-w-295 flex-col items-center gap-3">
            <SectionTitle
              title="Il tuo segno, le tue carte."
              text="Il Sole del tuo segno è tuo dal primo istante, e nessuno può portartelo via. Gli altri sei pianeti e l'Ascendente li scegli tu: gli astri propongono, tu disponi."
            />
            <p className="text-text-muted type-meta">Tocca una carta per guardarla da vicino.</p>
            {/* Telefono: la fila scorre di lato e compare tutta insieme (prima ogni carta si animava
                entrando di lato, mentre il dito la portava dentro); su desktop le carte a scaglioni */}
            <Reveal className="w-full max-w-230 sm:contents">
              <ul className="mt-5 grid w-full max-w-230 grid-cols-4 gap-4.5 max-sm:-mx-4 max-sm:flex max-sm:w-auto max-sm:snap-x max-sm:snap-mandatory max-sm:scroll-px-4 max-sm:[scrollbar-width:none] max-sm:gap-3 max-sm:overflow-x-auto max-sm:px-4 max-sm:pb-3.5 max-sm:[&::-webkit-scrollbar]:hidden">
                {DECK.map((card, i) => (
                  <Reveal
                    as="li"
                    key={card.alt}
                    delay={i * 70}
                    className="min-w-0 max-sm:flex-[0_0_46%] max-sm:translate-y-0 max-sm:snap-start max-sm:opacity-100 max-sm:transition-none"
                  >
                    <button
                      type="button"
                      onClick={() => setInspect(i)}
                      aria-label={`Guarda da vicino: ${card.alt}`}
                      className="block w-full cursor-zoom-in rounded-[9px] border-0 bg-transparent p-0 transition-transform duration-(--za-dur-base) ease-(--za-ease-out) hover:-translate-y-1.5 focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-gold-bright motion-reduce:transition-none"
                    >
                      <img
                        loading="lazy"
                        decoding="async"
                        width={400}
                        height={560}
                        src={card.thumb}
                        alt=""
                        className="block w-full rounded-[9px] shadow-[0_10px_20px_rgba(0,0,0,0.55)]"
                      />
                    </button>
                  </Reveal>
                ))}
              </ul>
            </Reveal>
          </div>
        </section>

        {/* ---------- Quattro dèi, un solo trono ---------- */}
        <section
          id="dei"
          aria-label="Scegli il tuo Dio"
          className="relative scroll-mt-(--shell-top) bg-bg px-4 pt-18 pb-22 xl:px-8"
        >
          <div className="mx-auto flex max-w-295 flex-col items-center gap-3">
            <SectionTitle
              title="Quattro dèi, un solo trono. Per chi combatti?"
              text="Ognuno potenzia le carte del suo elemento. Nessuno ammetterà mai di aver bisogno di te."
            />
            <ul className="mt-4.5 grid w-full max-w-190 grid-cols-2 gap-x-7 gap-y-9 max-sm:gap-x-3 max-sm:gap-y-5">
              {GODS.map((god, i) => (
                <Reveal as="li" key={god.name} delay={(i % 2) * 120}>
                  <GodStage {...god} />
                </Reveal>
              ))}
            </ul>
          </div>
        </section>

        {/* ---------- Come si gioca, sull'arena ---------- */}
        <section
          id="come"
          aria-label="Come si gioca"
          className="relative scroll-mt-(--shell-top) overflow-hidden px-4 pt-24 pb-26 max-sm:pt-14 max-sm:pb-16 xl:px-8"
        >
          <img
            src={arenaArt}
            alt=""
            loading="lazy"
            decoding="async"
            className="absolute inset-0 size-full object-cover"
          />
          <div
            aria-hidden="true"
            className="absolute inset-0 bg-[linear-gradient(180deg,var(--za-bg)_0%,color-mix(in_srgb,var(--za-bg)_55%,transparent)_22%,rgba(7,6,15,0.55)_70%,var(--za-bg)_100%)]"
          />
          <div className="relative mx-auto flex max-w-295 flex-col items-center gap-3">
            <Reveal>
              <h2 className="text-center text-text text-shadow-hero type-h1-m xl:type-h1">
                Tu componi il cielo. La partita si gioca da sola.
              </h2>
            </Reveal>
            <ol className="mt-8 grid w-full grid-cols-[repeat(auto-fit,minmax(15rem,1fr))] gap-5.5 max-sm:mt-6 max-sm:gap-3.5">
              {STEPS.map((step, i) => (
                <Reveal as="li" key={step.n} delay={i * 120}>
                  <TilePanel className="h-full">
                    <div className="flex flex-col gap-2.5 px-6 pt-6 pb-6">
                      <Medallion size={52}>
                        <span className="font-display text-[1.25rem] font-extrabold text-gold-bright">
                          {step.n}
                        </span>
                      </Medallion>
                      <h3 className="mt-1 type-h3 text-gold-bright">{step.title}</h3>
                      <p className="text-text-soft type-body">{step.text}</p>
                    </div>
                  </TilePanel>
                </Reveal>
              ))}
            </ol>
          </div>
        </section>

        {/* ---------- Novità, Ermes e l'invito finale ---------- */}
        <section
          id="iscriviti"
          aria-label="Iscrizione"
          className="relative scroll-mt-(--shell-top) bg-bg px-5 pt-20 pb-22 text-center max-sm:pt-14 max-sm:pb-16 xl:px-8"
        >
          <GoldEdge />
          <div className="mx-auto flex max-w-205 flex-wrap items-center justify-center gap-x-11 gap-y-7 text-left max-sm:text-center">
            {/* La carta di Ade, ancora coperta: il dorso spento con il lucchetto */}
            <Reveal className="relative w-50 flex-none">
              <span className="sr-only">La carta di Ade, ancora da sbloccare</span>
              <img
                loading="lazy"
                decoding="async"
                src={CARD_BACK}
                alt=""
                className="block w-50 rounded-[5%] shadow-[0_14px_30px_rgba(0,0,0,0.6)] brightness-40 saturate-50"
              />
              <span
                aria-hidden="true"
                className="absolute inset-0 flex flex-col items-center justify-center gap-3"
              >
                <Medallion size={64}>
                  <img
                    loading="lazy"
                    decoding="async"
                    src={imgAde}
                    alt=""
                    className="size-12 rounded-full opacity-70 grayscale"
                  />
                </Medallion>
                <span className="flex items-center gap-1.5 type-eyebrow tracking-[0.16em] text-gold-bright uppercase">
                  <Icon name="bloccato" size={14} />
                  Da sbloccare
                </span>
              </span>
            </Reveal>
            <Reveal
              delay={120}
              className="flex max-w-120 flex-[1_1_20rem] flex-col gap-3 max-sm:items-center"
            >
              <h2 className="text-text type-h1-m xl:type-h2">Nuove sorprese in arrivo.</h2>
              <p className="text-text-soft type-lore">
                Ogni mese un nuovo capitolo della storia e carte nuove da conquistare.
              </p>
            </Reveal>
          </div>

          <span aria-hidden="true" className="mx-auto my-16 block h-px max-w-140 bg-line" />

          <Reveal className="mx-auto flex max-w-180 flex-col items-center gap-4">
            <div className="zl-float" style={{ animationDuration: '6s' }}>
              <Medallion size={168} variant="large">
                <img
                  loading="lazy"
                  decoding="async"
                  src={ermes}
                  alt="Ermes, il messaggero degli dèi"
                  className="size-full rounded-full"
                />
              </Medallion>
            </div>
            <span className="type-eyebrow tracking-[0.16em] text-gold uppercase">
              Ermes · Messaggero degli dèi
            </span>
            <blockquote className="max-w-150 text-text-soft italic type-lore">
              «Porto messaggi agli dèi da tremila anni e non ho mai visto un giorno di ferie. Oggi
              il messaggio è per te: il trono è vuoto, lassù litigano e cercano Astromanti. Dimmi
              quando sei nato e ti consegno il Sole del tuo segno. Il resto del cielo te lo
              guadagni.»
            </blockquote>
            <h2 className="mt-2.5 text-text uppercase type-display-m xl:type-display">
              Diventa un Astromante
            </h2>
            <GoldLink
              hero
              size="l"
              to={PATHS.register}
              className="mt-2.5 max-w-[calc(100vw-2rem)] min-w-75 max-sm:min-w-0 max-sm:px-6 max-sm:tracking-[0.1em]"
            >
              Reclama il tuo Sole
            </GoldLink>
            <p className="text-text type-body-strong">
              Gratis. Con il tuo Sole avrai anche il primo mazzo e 3 pacchetti.
            </p>
            <Link
              to={PATHS.login}
              className="inline-flex min-h-11 items-center text-gold-bright type-body-strong hover:text-text"
            >
              Hai già un account? Accedi
            </Link>
          </Reveal>
        </section>
      </main>

      <LegalFooter current="home" />

      {inspect >= 0 && (
        <Suspense fallback={null}>
          <CardInspector
            cards={DECK.map(({ src, alt }) => ({ src, alt }))}
            index={inspect}
            onIndexChange={setInspect}
            onClose={() => setInspect(-1)}
          />
        </Suspense>
      )}
    </div>
  )
}
