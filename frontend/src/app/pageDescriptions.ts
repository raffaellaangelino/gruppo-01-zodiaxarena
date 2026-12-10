import { PATHS } from './paths.ts'

/** Descrizioni delle pagine pubbliche, dai testi della landing e della Guida. */
export const PAGE_DESCRIPTIONS = {
  landing:
    'Zodiax Arena è il gioco di carte collezionabili tra astrologia e mitologia greca. Gratis il Sole del tuo segno e altre 7 carte: componi il tuo Cielo e sfida il destino.',
  rules:
    "Il regolamento di Zodiax Arena: le carte pianeta, il mazzo di 7 pianeti e l'Ascendente, il combattimento, gli elementi, le Fazioni e come cresce la collezione.",
  privacy:
    "L'informativa privacy di Zodiax Arena: quali dati raccogliamo, perché e come li trattiamo.",
  login: 'Accedi a Zodiax Arena e torna al tuo Cielo, alle sfide e alla tua collezione di carte.',
  register:
    'Iscriviti a Zodiax Arena: scegli il tuo segno, ricevi gratis il Sole del tuo segno e inizia a sfidare gli altri Astromanti.',
} as const

export const PUBLIC_PAGE_META = [
  {
    path: PATHS.home,
    title: 'Zodiax Arena · Gioca con il tuo segno',
    description: PAGE_DESCRIPTIONS.landing,
  },
  { path: PATHS.rules, title: 'Regolamento · Zodiax Arena', description: PAGE_DESCRIPTIONS.rules },
  {
    path: PATHS.register,
    title: 'Registrati · Zodiax Arena',
    description: PAGE_DESCRIPTIONS.register,
  },
  { path: PATHS.login, title: 'Accedi · Zodiax Arena', description: PAGE_DESCRIPTIONS.login },
  {
    path: PATHS.privacy,
    title: 'Informativa privacy · Zodiax Arena',
    description: PAGE_DESCRIPTIONS.privacy,
  },
]
