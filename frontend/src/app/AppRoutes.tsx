import { lazy, Suspense } from 'react'
import { Navigate, Outlet, Route, Routes, useLocation } from 'react-router'
import { PATHS } from '@/app/paths'
import { GuestOnly } from '@/features/auth/components/GuestOnly'
import { RequireAuth } from '@/features/auth/components/RequireAuth'
import { OnboardingGate } from '@/features/onboarding/components/OnboardingGate'
import { NotFoundPage } from '@/pages/NotFoundPage'
import { AUTH_ENABLED } from '@/config/env'
import { PageLoading } from '@/app/PageLoading'

/*
 * Ogni area carica il proprio codice quando serve. Le cornici hanno una propria attesa,
 * mentre quella intorno a <Routes> copre il primo caricamento.
 */
const ArenaLayout = lazy(() =>
  import('@/app/arena/ArenaLayout').then((m) => ({ default: m.ArenaLayout })),
)
const BootGate = lazy(() => import('@/app/boot/BootGate').then((m) => ({ default: m.BootGate })))
const AppShell = lazy(() => import('@/app/shell/AppShell').then((m) => ({ default: m.AppShell })))
const LoginPage = lazy(() =>
  import('@/features/auth/pages/LoginPage').then((m) => ({ default: m.LoginPage })),
)
const ChallengesLayout = lazy(() =>
  import('@/features/challenges/components/ChallengesLayout').then((m) => ({
    default: m.ChallengesLayout,
  })),
)
const HomePage = lazy(() =>
  import('@/features/home/pages/HomePage').then((m) => ({ default: m.HomePage })),
)
const TradesLayout = lazy(() =>
  import('@/features/trades/components/TradesLayout').then((m) => ({ default: m.TradesLayout })),
)
const BackofficeShell = lazy(() =>
  import('@/features/backoffice/components/BackofficeShell').then((m) => ({
    default: m.BackofficeShell,
  })),
)

const ForgotPasswordPage = lazy(() =>
  import('@/features/auth/pages/ForgotPasswordPage').then((m) => ({
    default: m.ForgotPasswordPage,
  })),
)
const ResetPasswordPage = lazy(() =>
  import('@/features/auth/pages/ResetPasswordPage').then((m) => ({ default: m.ResetPasswordPage })),
)
const ChallengesHistoryPage = lazy(() =>
  import('@/features/challenges/pages/ChallengesHistoryPage').then((m) => ({
    default: m.ChallengesHistoryPage,
  })),
)
const ChallengesSentPage = lazy(() =>
  import('@/features/challenges/pages/ChallengesSentPage').then((m) => ({
    default: m.ChallengesSentPage,
  })),
)
const ChallengesToPlayPage = lazy(() =>
  import('@/features/challenges/pages/ChallengesToPlayPage').then((m) => ({
    default: m.ChallengesToPlayPage,
  })),
)
const NewChallengePage = lazy(() =>
  import('@/features/challenges/pages/NewChallengePage').then((m) => ({
    default: m.NewChallengePage,
  })),
)
const PlayChallengePage = lazy(() =>
  import('@/features/challenges/pages/PlayChallengePage').then((m) => ({
    default: m.PlayChallengePage,
  })),
)
const MatchReplayPage = lazy(() =>
  import('@/features/matches/pages/MatchReplayPage').then((m) => ({ default: m.MatchReplayPage })),
)
const MatchVerdictPage = lazy(() =>
  import('@/features/matches/pages/MatchVerdictPage').then((m) => ({
    default: m.MatchVerdictPage,
  })),
)
const GuidePage = lazy(() =>
  import('@/features/guide/pages/GuidePage').then((m) => ({ default: m.GuidePage })),
)
const PackOpeningPage = lazy(() =>
  import('@/features/shop/pages/PackOpeningPage').then((m) => ({ default: m.PackOpeningPage })),
)
const ShopPage = lazy(() =>
  import('@/features/shop/pages/ShopPage').then((m) => ({ default: m.ShopPage })),
)
const PublicGuidePage = lazy(() =>
  import('@/features/landing/pages/PublicGuidePage').then((m) => ({ default: m.PublicGuidePage })),
)
const PrivacyPage = lazy(() =>
  import('@/features/legal/pages/PrivacyPage').then((m) => ({ default: m.PrivacyPage })),
)
const FactionPage = lazy(() =>
  import('@/features/onboarding/pages/FactionPage').then((m) => ({ default: m.FactionPage })),
)
const RegisterPage = lazy(() =>
  import('@/features/registration/pages/RegisterPage').then((m) => ({ default: m.RegisterPage })),
)
const CollectionPage = lazy(() =>
  import('@/features/collection/pages/CollectionPage').then((m) => ({ default: m.CollectionPage })),
)
const SkyPage = lazy(() =>
  import('@/features/decks/pages/SkyPage').then((m) => ({ default: m.SkyPage })),
)
const TradesReceivedPage = lazy(() =>
  import('@/features/trades/pages/TradesReceivedPage').then((m) => ({
    default: m.TradesReceivedPage,
  })),
)
const TradesSentPage = lazy(() =>
  import('@/features/trades/pages/TradesSentPage').then((m) => ({ default: m.TradesSentPage })),
)
const TradesClosedPage = lazy(() =>
  import('@/features/trades/pages/TradesClosedPage').then((m) => ({ default: m.TradesClosedPage })),
)
const NewTradePage = lazy(() =>
  import('@/features/trades/pages/NewTradePage').then((m) => ({ default: m.NewTradePage })),
)
const PublicProfilePage = lazy(() =>
  import('@/features/player/pages/PublicProfilePage').then((m) => ({
    default: m.PublicProfilePage,
  })),
)
const ProfilePage = lazy(() =>
  import('@/features/player/pages/ProfilePage').then((m) => ({ default: m.ProfilePage })),
)
const ProfileFactionPage = lazy(() =>
  import('@/features/player/pages/FactionPage').then((m) => ({ default: m.FactionPage })),
)
const MissionsPage = lazy(() =>
  import('@/features/missions/pages/MissionsPage').then((m) => ({ default: m.MissionsPage })),
)
const SettingsPage = lazy(() =>
  import('@/features/settings/pages/SettingsPage').then((m) => ({ default: m.SettingsPage })),
)
const FriendsPage = lazy(() =>
  import('@/features/friends/pages/FriendsPage').then((m) => ({ default: m.FriendsPage })),
)
const GamePrivacyPage = lazy(() =>
  import('@/features/legal/pages/GamePrivacyPage').then((m) => ({ default: m.GamePrivacyPage })),
)
const BackofficeCardPage = lazy(() =>
  import('@/features/backoffice/pages/BackofficeCardPage').then((m) => ({
    default: m.BackofficeCardPage,
  })),
)
const BackofficeCardsPage = lazy(() =>
  import('@/features/backoffice/pages/BackofficeCardsPage').then((m) => ({
    default: m.BackofficeCardsPage,
  })),
)
const BackofficePacksPage = lazy(() =>
  import('@/features/backoffice/pages/BackofficePacksPage').then((m) => ({
    default: m.BackofficePacksPage,
  })),
)
const BackofficePackPage = lazy(() =>
  import('@/features/backoffice/pages/BackofficePackPage').then((m) => ({
    default: m.BackofficePackPage,
  })),
)
const BackofficeMissionPage = lazy(() =>
  import('@/features/backoffice/pages/BackofficeMissionPage').then((m) => ({
    default: m.BackofficeMissionPage,
  })),
)
const BackofficeMissionsPage = lazy(() =>
  import('@/features/backoffice/pages/BackofficeMissionsPage').then((m) => ({
    default: m.BackofficeMissionsPage,
  })),
)
const BackofficeAdminsPage = lazy(() =>
  import('@/features/backoffice/pages/BackofficeAdminsPage').then((m) => ({
    default: m.BackofficeAdminsPage,
  })),
)

/**
 * Mappa delle pagine.
 * - Pubbliche: privacy, regolamento e, sulla radice senza sessione, la landing (`RequireAuth`).
 * - Solo per chi non ha una sessione: accesso e registrazione.
 * - Riservate: prima `BootGate` carica i dati essenziali. Chi deve ancora scegliere la Fazione
 *   va alla scelta (`OnboardingGate`); gli altri entrano nel guscio con le barre, Home e sezioni.
 * - Percorso sconosciuto: la pagina 404 (tavola Sistema-404), per chi ha fatto l'accesso e per chi no.
 */
export function AppRoutes() {
  const { pathname } = useLocation()
  return (
    <Suspense fallback={<PageLoading plain={pathname === PATHS.home} />}>
      <Routes>
        <Route path={PATHS.privacy} element={<PrivacyPage />} />
        {/* Il link dell'email si apre dove capita, anche con una sessione aperta */}
        <Route path={PATHS.resetPassword} element={<ResetPasswordPage />} />
        <Route path={PATHS.rules} element={<PublicGuidePage />} />
        <Route element={<GuestOnly />}>
          <Route
            path={PATHS.login}
            element={AUTH_ENABLED ? <LoginPage /> : <Navigate to={PATHS.home} replace />}
          />
          <Route path={PATHS.forgotPassword} element={<ForgotPasswordPage />} />
          <Route
            path={PATHS.register}
            element={AUTH_ENABLED ? <RegisterPage /> : <Navigate to={PATHS.home} replace />}
          />
        </Route>
        <Route element={<RequireAuth />}>
          <Route
            element={
              <BootGate>
                <Outlet />
              </BootGate>
            }
          >
            <Route path={PATHS.welcomeFaction} element={<FactionPage />} />
            <Route element={<OnboardingGate />}>
              {/* Arena a schermo intero: fuori dal guscio con le barre */}
              <Route element={<ArenaLayout />}>
                <Route path={PATHS.playChallenge} element={<PlayChallengePage />} />
                <Route path={PATHS.match} element={<MatchReplayPage />} />
                <Route path={PATHS.matchVerdict} element={<MatchVerdictPage />} />
                {/* Apertura del pacchetto e tavolo dello scambio: a schermo intero, come nelle tavole */}
                <Route path={PATHS.packOpening} element={<PackOpeningPage />} />
                <Route path={PATHS.newTrade} element={<NewTradePage />} />
              </Route>
              {/* Backoffice (D-031): solo admin, con la sua barra; per gli altri porta alla Home */}
              <Route element={<BackofficeShell />}>
                <Route path={PATHS.backoffice} element={<BackofficeCardsPage kind="CREATURE" />} />
                <Route
                  path={PATHS.backofficeAscendants}
                  element={<BackofficeCardsPage kind="ASCENDANT" />}
                />
                <Route path={PATHS.backofficeNewCard} element={<BackofficeCardPage />} />
                <Route path={PATHS.backofficeCard} element={<BackofficeCardPage />} />
                <Route path={PATHS.backofficePacks} element={<BackofficePacksPage />} />
                <Route path={PATHS.backofficeNewPack} element={<BackofficePackPage />} />
                <Route path={PATHS.backofficePack} element={<BackofficePackPage />} />
                <Route path={PATHS.backofficeMissions} element={<BackofficeMissionsPage />} />
                <Route path={PATHS.backofficeNewMission} element={<BackofficeMissionPage />} />
                <Route path={PATHS.backofficeMission} element={<BackofficeMissionPage />} />
                <Route path={PATHS.backofficeAdmins} element={<BackofficeAdminsPage />} />
              </Route>
              <Route element={<AppShell />}>
                <Route path={PATHS.home} element={<HomePage />} />
                <Route path={PATHS.guide} element={<GuidePage />} />
                <Route path={PATHS.collection} element={<CollectionPage />} />
                <Route path={PATHS.deck} element={<SkyPage />} />
                <Route path={PATHS.shop} element={<ShopPage />} />
                <Route element={<ChallengesLayout />}>
                  <Route path={PATHS.challenges} element={<ChallengesToPlayPage />} />
                  <Route path={PATHS.challengesSent} element={<ChallengesSentPage />} />
                  <Route path={PATHS.challengesHistory} element={<ChallengesHistoryPage />} />
                  <Route path={PATHS.newChallenge} element={<NewChallengePage />} />
                </Route>
                <Route element={<TradesLayout />}>
                  <Route path={PATHS.trades} element={<TradesReceivedPage />} />
                  <Route path={PATHS.tradesSent} element={<TradesSentPage />} />
                  <Route path={PATHS.tradesClosed} element={<TradesClosedPage />} />
                </Route>
                {/* Le notifiche sono un pannello sulla campanella: il vecchio indirizzo porta alla Home */}
                <Route path={PATHS.notifications} element={<Navigate to={PATHS.home} replace />} />
                <Route path={PATHS.missions} element={<MissionsPage />} />
                <Route path={PATHS.settings} element={<SettingsPage />} />
                <Route path={PATHS.gamePrivacy} element={<GamePrivacyPage />} />
                <Route path={PATHS.friends} element={<FriendsPage />} />
                <Route path={PATHS.groups} element={<Navigate to={PATHS.friends} replace />} />
                <Route path={PATHS.profile} element={<ProfilePage />} />
                <Route path={PATHS.playerProfile} element={<PublicProfilePage />} />
                <Route path={PATHS.faction} element={<ProfileFactionPage />} />
              </Route>
            </Route>
          </Route>
        </Route>
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </Suspense>
  )
}
