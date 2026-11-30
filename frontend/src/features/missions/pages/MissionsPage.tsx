import { Icon } from '@/components/ui/Icon'
import { LineTitle } from '@/components/ui/LineTitle'
import { TilePanel } from '@/components/panels/TilePanel'
import { PorticoBackdrop } from '@/components/layout/PorticoBackdrop'
import { shouldUseMocks } from '@/config/env'
import { MissionSection, type MissionTask } from '@/features/missions/components/MissionSection'
import { SpecialMissionPanel } from '@/features/missions/components/SpecialMissionPanel'
import './missions.css'

/*
 * Missioni della tavola Missioni, con i premi dell'economia del 12/11 (giornaliere 5 crediti,
 * settimanali 25). Sono dati di esempio (`shouldUseMocks`), con l'etichetta "Dati di esempio":
 * il backend delle missioni non esiste ancora.
 */
const DAILY_MISSIONS: readonly MissionTask[] = [
  { id: 'daily-play', title: 'Gioca 2 sfide', done: 2, total: 2, reward: 5 },
  { id: 'daily-scroll', title: 'Guarda un Rotolo fino al Verdetto', done: 1, total: 1, reward: 5 },
  { id: 'daily-pack', title: 'Apri un pacchetto', done: 0, total: 1, reward: 5 },
]

const WEEKLY_MISSIONS: readonly MissionTask[] = [
  { id: 'weekly-wins', title: 'Vinci 5 sfide', done: 3, total: 5, reward: 25 },
  { id: 'weekly-trades', title: 'Proponi 2 scambi', done: 1, total: 2, reward: 25 },
  { id: 'weekly-recycle', title: 'Ricicla 5 doppioni', done: 0, total: 5, reward: 25 },
]

/**
 * Missioni del giorno e della settimana e sfida speciale. Con il backend vero, finché il server
 * non conta i progressi, la pagina dice come funzioneranno invece di mostrare numeri finti.
 */
export function MissionsPage() {
  return (
    <main className="missions-page">
      <title>Missioni · Zodiax Arena</title>
      <PorticoBackdrop />
      <div className="missions-page__inner">
        <header className="missions-page__header">
          <h1>Missioni</h1>
        </header>

        {shouldUseMocks() ? (
          <div className="missions-page__layout">
            <div className="missions-page__sections">
              <MissionSection
                title="Del giorno"
                reset="Si rinnovano tra 6 ore"
                missions={DAILY_MISSIONS}
              />
              <MissionSection
                title="Della settimana"
                reset="Si rinnovano lunedì"
                missions={WEEKLY_MISSIONS}
              />
            </div>
            <aside aria-label="Sfida speciale">
              <SpecialMissionPanel />
            </aside>
          </div>
        ) : (
          <MissionsComing />
        )}
      </div>
    </main>
  )
}

/** Le missioni non sono ancora attive: cosa saranno e quanto valgono (economia del 12/11). */
function MissionsComing() {
  const kinds = [
    { title: 'Del giorno', text: 'Tre obiettivi, 5 crediti ciascuno.' },
    { title: 'Della settimana', text: 'Tre obiettivi, 25 crediti ciascuno.' },
    {
      title: 'Sfida speciale',
      text: "Una a settimana, 30 crediti; una volta al mese anche l'Ascendente del segno della stagione.",
    },
  ]
  return (
    <TilePanel className="missions-coming">
      <div className="missions-coming__content">
        <LineTitle as="h2" textClassName="mission-section__title">
          In arrivo
        </LineTitle>
        <p className="missions-coming__lead">
          Le missioni si attivano appena il server terrà il conto dei tuoi progressi. I crediti
          arriveranno da soli quando ne completi una.
        </p>
        <ul className="missions-coming__list">
          {kinds.map((kind) => (
            <li key={kind.title}>
              <Icon name="missione" size={18} />
              <span>
                <b>{kind.title}</b> · {kind.text}
              </span>
            </li>
          ))}
        </ul>
      </div>
    </TilePanel>
  )
}
