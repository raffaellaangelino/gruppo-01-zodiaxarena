import { PATHS } from '@/app/paths'
import { TilePanel } from '@/components/panels/TilePanel'
import { Coin } from '@/components/ui/Coin'
import { Icon } from '@/components/ui/Icon'
import { LineTitle } from '@/components/ui/LineTitle'
import { GoldLink } from '@/components/ui/GoldButton'

/**
 * Sfida speciale della settimana e nota sui crediti (tavola Missioni). Premi dell'economia del
 * 12/11: 30 crediti, una volta al mese l'Ascendente del segno della stagione. Solo con i dati di
 * esempio: la sfida speciale non esiste ancora nel backend.
 */
export function SpecialMissionPanel() {
  return (
    <div className="missions-aside">
      <TilePanel className="special-mission">
        <div className="special-mission__content">
          <LineTitle as="h2" textClassName="special-mission__title">
            Sfida speciale
          </LineTitle>
          <p className="special-mission__description">
            Una volta a settimana, contro un avversario scelto dal torneo.
          </p>
          <div className="special-mission__reward">
            <span className="special-mission__reward-item">
              <Coin size={19} />
              +30 crediti
            </span>
            <span className="special-mission__reward-item">
              <Icon name="ascendente" size={18} />
              Ascendente del segno della stagione · una volta al mese
            </span>
          </div>
          <div className="special-mission__timer">
            <Icon name="scadenza" size={14} />
            Disponibile fino a domenica
          </div>
          <GoldLink to={PATHS.challenges} size="m" className="special-mission__action">
            Gioca la sfida speciale
          </GoldLink>
        </div>
      </TilePanel>

      <TilePanel className="mission-note">
        <div className="mission-note__content">
          <Icon name="info" size={20} />
          <p>
            I crediti arrivano da soli quando completi una missione. Se salti un giorno non perdi
            niente.
          </p>
        </div>
      </TilePanel>
    </div>
  )
}
