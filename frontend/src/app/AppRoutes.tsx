import { Navigate, Outlet, Route, Routes } from 'react-router'
import { ArenaLayout } from '@/app/arena/ArenaLayout'
import { BootGate } from '@/app/boot/BootGate'
import { PATHS } from '@/app/paths'
import { AppShell } from '@/app/shell/AppShell'
import { GuestOnly } from '@/features/auth/components/GuestOnly'
import { ForgotPasswordPage } from '@/features/auth/pages/ForgotPasswordPage'
import { ResetPasswordPage } from '@/features/auth/pages/ResetPasswordPage'
import { RequireAuth } from '@/features/auth/components/RequireAuth'
import { LoginPage } from '@/features/auth/pages/LoginPage'
import { ChallengesLayout } from '@/features/challenges/components/ChallengesLayout'
import { ChallengesHistoryPage } from '@/features/challenges/pages/ChallengesHistoryPage'
import { ChallengesSentPage } from '@/features/challenges/pages/ChallengesSentPage'
import { ChallengesToPlayPage } from '@/features/challenges/pages/ChallengesToPlayPage'
import { NewChallengePage } from '@/features/challenges/pages/NewChallengePage'
import { PlayChallengePage } from '@/features/challenges/pages/PlayChallengePage'
import { MatchReplayPage } from '@/features/matches/pages/MatchReplayPage'
import { MatchVerdictPage } from '@/features/matches/pages/MatchVerdictPage'
import { HomePage } from '@/features/home/pages/HomePage'
import { GuidePage } from '@/features/guide/pages/GuidePage'
import { PackOpeningPage } from '@/features/shop/pages/PackOpeningPage'
import { ShopPage } from '@/features/shop/pages/ShopPage'
import { PublicGuidePage } from '@/features/landing/pages/PublicGuidePage'
import { PrivacyPage } from '@/features/legal/pages/PrivacyPage'
import { OnboardingGate } from '@/features/onboarding/components/OnboardingGate'
import { FactionPage } from '@/features/onboarding/pages/FactionPage'
import { RegisterPage } from '@/features/registration/pages/RegisterPage'
import { CollectionPage } from '@/features/collection/pages/CollectionPage'
import { SkyPage } from '@/features/decks/pages/SkyPage'
import { TradesLayout } from '@/features/trades/components/TradesLayout'
import { TradesReceivedPage } from '@/features/trades/pages/TradesReceivedPage'
import { TradesSentPage } from '@/features/trades/pages/TradesSentPage'
import { TradesClosedPage } from '@/features/trades/pages/TradesClosedPage'
import { NewTradePage } from '@/features/trades/pages/NewTradePage'
import { PublicProfilePage } from '@/features/player/pages/PublicProfilePage'
import { ProfilePage } from '@/features/player/pages/ProfilePage'
import { FactionPage as ProfileFactionPage } from '@/features/player/pages/FactionPage'
import { MissionsPage } from '@/features/missions/pages/MissionsPage'
import { SettingsPage } from '@/features/settings/pages/SettingsPage'
import { FriendsPage } from '@/features/friends/pages/FriendsPage'
import { SectionPlaceholder } from '@/pages/SectionPlaceholder'
import { BackofficeShell } from '@/features/backoffice/components/BackofficeShell'
import { BackofficeCardPage } from '@/features/backoffice/pages/BackofficeCardPage'
import { BackofficeCardsPage } from '@/features/backoffice/pages/BackofficeCardsPage'
import { BackofficePacksPage } from '@/features/backoffice/pages/BackofficePacksPage'
import { BackofficePackPage } from '@/features/backoffice/pages/BackofficePackPage'
import { BackofficeMissionPage } from '@/features/backoffice/pages/BackofficeMissionPage'
import { BackofficeMissionsPage } from '@/features/backoffice/pages/BackofficeMissionsPage'
import { BackofficeAdminsPage } from '@/features/backoffice/pages/BackofficeAdminsPage'
import { AUTH_ENABLED } from '@/config/env'

/** Sezioni non ancora costruite: tengono il posto finché arriva la loro issue. */
const PLACEHOLDERS: { path: string; title: string }[] = [
  { path: PATHS.deck, title: 'Il tuo Cielo' },
  { path: PATHS.challenges, title: 'Sfide' },
  { path: PATHS.newChallenge, title: 'Nuova sfida' },
  { path: PATHS.trades, title: 'Scambi' },
]

/**
 * Mappa delle pagine.
 * - Pubbliche: privacy, regolamento e, sulla radice senza sessione, la landing (`RequireAuth`).
 * - Solo per chi non ha una sessione: accesso e registrazione.
 * - Riservate: prima `BootGate` carica i dati essenziali. Chi deve ancora scegliere la Fazione
 *   va alla scelta (`OnboardingGate`); gli altri entrano nel guscio con le barre, Home e sezioni.
 * - Percorso sconosciuto: alla Home (la pagina 404 del design arriverà con gli stati di sistema).
 */
export function AppRoutes() {
  return (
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
              <Route path={PATHS.friends} element={<FriendsPage />} />
              <Route path={PATHS.groups} element={<Navigate to={PATHS.friends} replace />} />
              {PLACEHOLDERS.map(({ path, title }) => (
                <Route key={path} path={path} element={<SectionPlaceholder title={title} />} />
              ))}
              <Route path={PATHS.profile} element={<ProfilePage />} />
              <Route path={PATHS.playerProfile} element={<PublicProfilePage />} />
              <Route path={PATHS.faction} element={<ProfileFactionPage />} />
            </Route>
          </Route>
        </Route>
      </Route>
      <Route path="*" element={<Navigate to={PATHS.home} replace />} />
    </Routes>
  )
}
