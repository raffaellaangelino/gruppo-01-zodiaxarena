/*
 * Dati del regolamento per i giocatori, alla lettera da `regolamento.html` di Giordano (`main`,
 * 21/11): valori di segni e pianeti, Dei, case, i passi dello scontro d'esempio. Sono i numeri del
 * regolamento: se cambiano le regole, si cambiano qui e nella pagina di Giordano insieme.
 */

/** Variante testuale: i glifi restano segni, non emoji colorate. */
export const VS = '︎'
export const glyph = (s: string) => s + VS

export type Planet = 'Sole' | 'Luna' | 'Marte' | 'Giove' | 'Saturno' | 'Mercurio' | 'Venere'
export type Sign =
  | 'Ariete'
  | 'Toro'
  | 'Gemelli'
  | 'Cancro'
  | 'Leone'
  | 'Vergine'
  | 'Bilancia'
  | 'Scorpione'
  | 'Sagittario'
  | 'Capricorno'
  | 'Acquario'
  | 'Pesci'
export type Elem = 'Fuoco' | 'Acqua' | 'Terra' | 'Aria'

/** Ordine del catalogo (numerazione delle carte). */
export const PL: Planet[] = ['Sole', 'Luna', 'Marte', 'Giove', 'Saturno', 'Mercurio', 'Venere']
/** Ordine del mazzo (dalla più rara). */
export const PORD: Planet[] = ['Sole', 'Marte', 'Luna', 'Giove', 'Saturno', 'Mercurio', 'Venere']
/** Pianeta: bonus ATK, bonus DEF, rarità, glifo. */
export const PB: Record<Planet, [number, number, string, string]> = {
  Sole: [9, 8, 'Leggendaria', '☉'],
  Marte: [7, 4, 'Epica', '♂'],
  Luna: [5, 6, 'Epica', '☽'],
  Giove: [4, 2, 'Rara', '♃'],
  Saturno: [2, 4, 'Rara', '♄'],
  Mercurio: [2, 0, 'Comune', '☿'],
  Venere: [0, 2, 'Comune', '♀'],
}
export const SG: Sign[] = [
  'Ariete',
  'Toro',
  'Gemelli',
  'Cancro',
  'Leone',
  'Vergine',
  'Bilancia',
  'Scorpione',
  'Sagittario',
  'Capricorno',
  'Acquario',
  'Pesci',
]
/** Segno: ATK, DEF, elemento, glifo (Aria: valori tirati coi dadi). */
export const SB: Record<Sign, [number, number, Elem, string]> = {
  Ariete: [13, 7, 'Fuoco', '♈'],
  Toro: [8, 12, 'Terra', '♉'],
  Gemelli: [0, 0, 'Aria', '♊'],
  Cancro: [7, 13, 'Acqua', '♋'],
  Leone: [12, 8, 'Fuoco', '♌'],
  Vergine: [10, 10, 'Terra', '♍'],
  Bilancia: [0, 0, 'Aria', '♎'],
  Scorpione: [8, 12, 'Acqua', '♏'],
  Sagittario: [10, 10, 'Fuoco', '♐'],
  Capricorno: [12, 8, 'Terra', '♑'],
  Acquario: [0, 0, 'Aria', '♒'],
  Pesci: [10, 10, 'Acqua', '♓'],
}
export const ELS: Elem[] = ['Fuoco', 'Acqua', 'Terra', 'Aria']
export const ELC: Record<Elem, string> = {
  Fuoco: 'var(--za-el-fuoco)',
  Acqua: 'var(--za-el-acqua)',
  Terra: 'var(--za-el-terra)',
  Aria: 'var(--za-el-aria)',
}
export const BEATS: Record<Elem, Elem> = {
  Acqua: 'Fuoco',
  Fuoco: 'Terra',
  Terra: 'Aria',
  Aria: 'Acqua',
}

export type GodName = 'Efesto' | 'Poseidone' | 'Demetra' | 'Era' | 'Ade'
/** Dio: nome, elemento, bonus ATK, bonus DEF, potere. */
export const GODS: [GodName, Elem | null, number, number, string][] = [
  ['Efesto', 'Fuoco', 2, 0, '+2 ATK alle tue creature di Fuoco'],
  ['Poseidone', 'Acqua', 0, 3, "+3 DEF alle tue creature d'Acqua"],
  ['Demetra', 'Terra', 1, 1, '+1 ATK e +1 DEF alle tue creature di Terra'],
  ['Era', 'Aria', 1, 1, "+1 ATK e +1 DEF alle tue creature d'Aria"],
  ['Ade', null, 0, 0, '+1 PV per ogni creatura avversaria che muore, fino ai tuoi PV iniziali'],
]
export const godOf = (n: GodName) => GODS.find((g) => g[0] === n)!

export type Lane = 'in' | 'hit' | 'die' | 'first' | 'surv' | 'game'
/** Casa: numero, nome, effetto, quando, corsia. */
export const HOUSES: [string, string, string, string, Lane][] = [
  ['I', 'Il sé', '+2 DEF', "all'ingresso", 'in'],
  ['II', 'Risorse', 'Scudo: assorbe i primi 4 danni subiti', 'al primo colpo ricevuto', 'hit'],
  ['III', 'Comunicazione', '+2 ATK alla tua creatura successiva', 'quando muore', 'die'],
  ['IV', 'Radici', '−4 al danno che arriva ai tuoi PV', 'quando muore da sola', 'die'],
  ['V', 'Gioco', 'Tira un dado: da +0 a +3 ATK', "all'ingresso", 'in'],
  ['VI', 'Lavoro e salute', '+3 ATK', 'nel suo primo round', 'first'],
  ['VII', 'Relazioni', '−2 ATK alla creatura avversaria', 'nel suo primo round', 'first'],
  ['VIII', 'Morte e trasformazione', '3 danni alla creatura avversaria', 'quando muore', 'die'],
  ['IX', 'Viaggi', "2 danni diretti all'avversario", 'se sopravvive al primo round', 'surv'],
  ['X', 'Ambizione', '+3 ATK', 'quando hai PV pari o inferiori', 'game'],
  [
    'XI',
    'Amicizie',
    '+3 ATK per ogni carta del suo elemento ancora nel mazzo (max +6)',
    "all'ingresso",
    'in',
  ],
  ['XII', 'Inconscio', '+3 ATK', 'dal terzo round della partita', 'game'],
]
export const LANES: [Lane, string][] = [
  ['in', "All'ingresso in gioco"],
  ['first', 'Nel suo primo round'],
  ['hit', 'Al primo colpo ricevuto'],
  ['surv', 'Se sopravvive al primo round'],
  ['game', 'Durante la partita'],
  ['die', 'Quando muore'],
]

export const di = (e: string) => (e === 'Acqua' || e === 'Aria' ? "d'" + e : 'di ' + e)
export const isAria = (s: Sign) => SB[s][2] === 'Aria'
/** Codice della carta nel catalogo (nome del file dell'illustrazione). */
export const cardCode = (p: Planet, s: Sign) =>
  `za-${String(PL.indexOf(p) * 12 + SG.indexOf(s) + 1).padStart(3, '0')}-${p.toLowerCase()}-${s.toLowerCase()}`
export const ascCode = (s: Sign) =>
  `za-asc-${String(SG.indexOf(s) + 1).padStart(2, '0')}-ascendente-${s.toLowerCase()}`
/** ATK e DEF da 4 a 16: due dadi da 4, per 2. */
export const roll = () =>
  (1 + Math.floor(Math.random() * 4) + 1 + Math.floor(Math.random() * 4)) * 2

/** Punti della carta d'esempio (Marte in Leone): posizione in %, ingrandimento, testo. */
export const HS: { x: number; y: number; z?: number; t: string; d: string }[] = [
  {
    x: 15.5,
    y: 6.4,
    t: 'Rarità',
    d: 'Dipende dal pianeta. Il Sole è Leggendario; Marte e Luna sono Epici; Giove e Saturno Rari; Mercurio e Venere Comuni.',
  },
  {
    x: 50,
    y: 11.5,
    t: 'Casa',
    d: "Il numero romano è la casa della carta, che le dà un'abilità. Al lancio tutte le carte sono in Casa I: +2 DEF quando entrano in gioco.",
  },
  {
    x: 90,
    y: 6.4,
    t: 'Elemento',
    d: "L'icona in alto a destra è l'elemento del segno: Fuoco per il Leone. Decide il vantaggio negli scontri e quale Dio rafforza la carta.",
  },
  {
    x: 16,
    y: 79.5,
    t: 'ATK 19',
    d: 'Il danno che la creatura infligge a ogni colpo. Qui: 12 del Leone + 7 di Marte.',
  },
  {
    x: 84,
    y: 79.5,
    t: 'DEF 12',
    d: 'La resistenza della creatura. I colpi la consumano; a 0 la creatura muore. Qui: 8 del Leone + 4 di Marte.',
  },
  {
    x: 16,
    y: 85,
    z: 5.5,
    t: 'Pianeta',
    d: 'Il simbolo in basso a sinistra è il pianeta: ♂ Marte. Dà la rarità e un bonus ai valori: +7 ATK e +4 DEF.',
  },
  {
    x: 83.5,
    y: 85,
    z: 5.5,
    t: 'Segno',
    d: 'Il simbolo in basso a destra è il segno: ♌ Leone. Decide la forma della creatura e il suo elemento. Il Leone è di Fuoco e vale 12 ATK e 8 DEF: più attacco che difesa.',
  },
]

export interface Fighter {
  p: Planet
  s: Sign
  a: number
  d: number
  hit?: number
  dead?: boolean
}
export interface Step {
  ph: string
  h: string
  t: string
  av?: 'moire'
  calc?: [string, string][]
  A: Fighter | null
  B: Fighter | null
  pvA: number
  pvB: number
  rule?: string
  end?: boolean
}
// Esempio con le regole attuali: tutte le carte in Casa I (+2 DEF), senza Fazione e Ascendente.
const A1 = { p: 'Saturno', s: 'Scorpione' } as const
const B1 = { p: 'Venere', s: 'Toro' } as const
const B2 = { p: 'Mercurio', s: 'Leone' } as const
export const STEPS: Step[] = [
  {
    ph: 'Preparazione',
    h: 'Le Moire mescolano i mazzi',
    av: 'moire',
    t: "Il server mescola le 7 carte di ciascun giocatore: nessuno può scegliere l'ordine. Entrambi partite da 10 PV.",
    A: null,
    B: null,
    pvA: 10,
    pvB: 10,
  },
  {
    ph: 'Entrata in campo',
    h: 'Ognuno mette in campo la prima carta',
    t: 'In campo, ai valori stampati si aggiungono i bonus. Acqua e Terra sono neutri: nessun vantaggio.',
    calc: [
      ['Saturno in Scorpione', 'ATK 10 · DEF 16 + 1 Acqua + 2 Casa I = 19'],
      ['Venere in Toro', 'ATK 8 · DEF 14 + 2 Casa I = 16'],
    ],
    A: { ...A1, a: 10, d: 19 },
    B: { ...B1, a: 8, d: 16 },
    pvA: 10,
    pvB: 10,
  },
  {
    ph: 'Round 1',
    h: 'Si colpiscono insieme',
    t: "Ognuno toglie il proprio ATK dalla DEF dell'altro. Nessuna creatura arriva a 0, quindi si combatte ancora: i danni restano.",
    calc: [
      ['Saturno in Scorpione', 'DEF 19 − 8 = 11'],
      ['Venere in Toro', 'DEF 16 − 10 = 6'],
    ],
    A: { ...A1, a: 10, d: 11, hit: 8 },
    B: { ...B1, a: 8, d: 6, hit: 10 },
    pvA: 10,
    pvB: 10,
    rule: 'Nessuna creatura muore → nuovo round.',
  },
  {
    ph: 'Round 2',
    h: 'Muore una sola creatura',
    t: 'Il Toro scende sotto zero e muore; lo Scorpione resta in campo con 3 DEF. Quando muore una sola creatura, il suo giocatore perde PV pari al danno in eccesso.',
    calc: [
      ['Danno in eccesso', '10 − 6 = 4'],
      ['Abilità della Terra', '− 1'],
      ["L'avversario perde", '3 PV'],
    ],
    A: { ...A1, a: 10, d: 3, hit: 8 },
    B: { ...B1, a: 8, d: -4, hit: 10, dead: true },
    pvA: 10,
    pvB: 7,
    rule: 'Muore una sola creatura → il suo giocatore perde PV.',
  },
  {
    ph: 'Nuova carta',
    h: 'Chi ha perso la creatura pesca',
    t: "L'avversario mette in campo Mercurio in Leone. L'Acqua spegne il Fuoco: il tuo Scorpione ha +1 ATK in questo duello.",
    calc: [
      ['Saturno in Scorpione', 'ATK 10 + 1 vantaggio = 11 · DEF 3'],
      ['Mercurio in Leone', 'ATK 14 + 1 Fuoco = 15 · DEF 8 + 2 Casa I = 10'],
    ],
    A: { ...A1, a: 11, d: 3 },
    B: { ...B2, a: 15, d: 10 },
    pvA: 10,
    pvB: 7,
    rule: 'Vantaggio di elemento → +1 ATK.',
  },
  {
    ph: 'Round 3',
    h: 'Muoiono entrambe',
    t: 'Lo Scorpione toglie 11 e il Leone scende sotto zero; il Leone toglie 15 e lo Scorpione muore. Quando cadono insieme, nessuno perde PV.',
    calc: [
      ['Mercurio in Leone', 'DEF 10 − 11 = −1'],
      ['Saturno in Scorpione', 'DEF 3 − 15 = −12'],
    ],
    A: { ...A1, a: 11, d: -12, hit: 15, dead: true },
    B: { ...B2, a: 15, d: -1, hit: 11, dead: true },
    pvA: 10,
    pvB: 7,
    rule: 'Muoiono entrambe → nessuno perde PV.',
  },
  {
    ph: 'E così via',
    h: 'Si va avanti fino al KO',
    t: "Ognuno pesca la carta successiva e il ciclo riparte. Sei avanti 10 a 7: vince chi porta l'altro a 0 PV.",
    A: null,
    B: null,
    pvA: 10,
    pvB: 7,
    end: true,
  },
]
