/** Avvia il download della pagina corrente mentre partono i dati di avvio. */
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
]

const PUBLIC_PAGES = new Map<string, () => Promise<unknown>>([
  ['/regolamento', () => import('@/features/landing/pages/PublicGuidePage')],
  ['/privacy', () => import('@/features/legal/pages/PrivacyPage')],
  ['/accedi', () => import('@/features/auth/pages/LoginPage')],
  ['/registrati', () => import('@/features/registration/pages/RegisterPage')],
  ['/recupera-password', () => import('@/features/auth/pages/ForgotPasswordPage')],
  ['/reset-password', () => import('@/features/auth/pages/ResetPasswordPage')],
])

/** Le altre sezioni si caricano quando si naviga, senza competere con la pagina aperta. */
export function preloadCurrentPage(pathname: string, authenticated: boolean) {
  const publicPage = PUBLIC_PAGES.get(pathname.replace(/\/+$/, ''))
  if (publicPage) {
    void publicPage()
    return
  }
  if (!authenticated) {
    if (pathname === '/') void import('@/features/landing/pages/LandingPage')
    return
  }

  void import('@/app/boot/BootGate')
  if (/^\/partite\/[^/]+\/verdetto\/?$/.test(pathname)) {
    void import('@/features/matches/pages/MatchVerdictPage')
  } else if (pathname.startsWith('/partite/')) {
    void import('@/features/matches/pages/MatchReplayPage')
  } else if (pathname === '/') {
    void import('@/app/shell/AppShell')
    void import('@/features/home/pages/HomePage')
  } else {
    const load = PAGES.find(([path]) => pathname === path || pathname.startsWith(path + '/'))?.[1]
    void load?.()
  }
}
