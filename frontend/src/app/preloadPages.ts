/**
 * Scaricamento anticipato dei pezzi delle pagine (rev. 07/12, prestazioni sul telefono).
 *
 * Le pagine sono pezzi separati (vedi AppRoutes): senza aiuto, quello della pagina aperta partiva
 * solo dopo i dati di avvio (BootGate), in catena. Qui (1) il pezzo della pagina aperta si chiede
 * subito, in parallelo ai dati; (2) quando il telefono è libero si scaricano le sezioni principali,
 * così passare dall'una all'altra è immediato. Gli `import()` sono gli stessi di AppRoutes: il
 * browser li scarica una volta sola.
 */
const PAGES: [prefix: string, load: () => Promise<unknown>][] = [
  ['/collezione/cielo', () => import('@/features/decks/pages/SkyPage')],
  ['/collezione', () => import('@/features/collection/pages/CollectionPage')],
  ['/negozio/apertura', () => import('@/features/shop/pages/PackOpeningPage')],
  ['/negozio', () => import('@/features/shop/pages/ShopPage')],
  ['/sfide/inviate', () => import('@/features/challenges/pages/ChallengesSentPage')],
  ['/sfide/storico', () => import('@/features/challenges/pages/ChallengesHistoryPage')],
  ['/sfide/nuova', () => import('@/features/challenges/pages/NewChallengePage')],
  ['/sfide', () => import('@/features/challenges/pages/ChallengesToPlayPage')],
  ['/scambi/nuovo', () => import('@/features/trades/pages/NewTradePage')],
  ['/scambi/inviati', () => import('@/features/trades/pages/TradesSentPage')],
  ['/scambi/conclusi', () => import('@/features/trades/pages/TradesClosedPage')],
  ['/scambi', () => import('@/features/trades/pages/TradesReceivedPage')],
  ['/missioni', () => import('@/features/missions/pages/MissionsPage')],
  ['/profilo', () => import('@/features/player/pages/ProfilePage')],
  ['/amici', () => import('@/features/friends/pages/FriendsPage')],
  ['/fazione', () => import('@/features/player/pages/FactionPage')],
  ['/impostazioni', () => import('@/features/settings/pages/SettingsPage')],
  ['/guida', () => import('@/features/guide/pages/GuidePage')],
  ['/registrati', () => import('@/features/registration/pages/RegisterPage')],
]

/** Le sezioni della barra in basso: quelle in cui si passa più spesso. */
const MAIN = ['/collezione', '/collezione/cielo', '/negozio', '/sfide', '/scambi']

const loaderFor = (path: string) => PAGES.find(([prefix]) => path.startsWith(prefix))?.[1]

/** Chiede subito il pezzo della pagina aperta (verdetto e partita hanno un percorso a parte). */
export function preloadCurrentPage(pathname: string) {
  if (/^\/partite\/[^/]+\/verdetto/.test(pathname))
    void import('@/features/matches/pages/MatchVerdictPage')
  else if (pathname.startsWith('/partite/')) void import('@/features/matches/pages/MatchReplayPage')
  else void loaderFor(pathname)?.()
}

/**
 * Dopo il caricamento, a telefono libero, scarica le sezioni principali (solo per chi ha fatto
 * l'accesso). Aspetta qualche secondo: su rete lenta toglieva banda alle immagini della pagina
 * aperta. Niente se il telefono chiede di risparmiare dati o è su una rete lenta.
 */
export function prefetchMainPages() {
  const net = (
    navigator as Navigator & { connection?: { saveData?: boolean; effectiveType?: string } }
  ).connection
  if (net?.saveData || /(^|-)2g|3g/.test(net?.effectiveType ?? '')) return
  const run = () => MAIN.forEach((path) => void loaderFor(path)?.())
  setTimeout(() => {
    // Safari non ha requestIdleCallback: lì si parte subito dopo l'attesa
    if (typeof window.requestIdleCallback === 'function')
      window.requestIdleCallback(run, { timeout: 4000 })
    else run()
  }, 4000)
}
