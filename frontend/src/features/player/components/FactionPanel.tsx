import { Link } from 'react-router'
import { PATHS } from '@/app/paths'
import { ElementEmblem } from '@/components/game/ElementEmblem'
import { TilePanel } from '@/components/panels/TilePanel'
import { LineTitle } from '@/components/ui/LineTitle'
import { Medallion } from '@/components/ui/Medallion'
import type { Faction } from '@/domain/game'
import { GOD_LABELS, GOD_REALMS } from '@/domain/labels'
import { GOD_PORTRAITS } from '@/features/onboarding/godPortraits'

/** Proprietà di {@link FactionPanel}. */
export interface FactionPanelProps {
  faction: Faction
  /**
   * Sul tuo profilo: quante creature del tuo Cielo prendono il bonus, e "Le Fazioni ›".
   * Sul profilo pubblico non c'è.
   */
  benefiting?: number
}

/**
 * Pannello della Fazione (tavole Profilo e Profilo-Pubblico): il ritratto del Dio con lo stemma,
 * il potere e il suo effetto. Sul tuo profilo anche quante creature del tuo Cielo ne beneficiano.
 */
export function FactionPanel({ faction, benefiting }: FactionPanelProps) {
  const realm = GOD_REALMS[faction.god]
  return (
    <TilePanel aria-label="Fazione">
      <div className="flex flex-col gap-3 px-6 pt-5 pb-5 [@media(max-height:50rem)]:gap-2 [@media(max-height:50rem)]:pt-4 [@media(max-height:50rem)]:pb-4">
        <LineTitle stretch>Fazione</LineTitle>
        <div
          className="relative flex h-28 items-end overflow-hidden rounded-[3px] bg-medallion-core bg-size-[112%_auto] bg-position-[50%_24%] bg-no-repeat [@media(max-height:50rem)]:h-16"
          style={{ backgroundImage: `url(${GOD_PORTRAITS[faction.god]})` }}
        >
          <span
            aria-hidden="true"
            className="absolute inset-0 bg-linear-to-t from-surface/95 to-surface/0"
          />
          <span className="relative flex items-center gap-3 p-3">
            <Medallion size={48}>
              <ElementEmblem element={faction.element} size={40} />
            </Medallion>
            <span className="font-display text-[1.125rem] font-bold text-text">
              {GOD_LABELS[faction.god].name} · {realm.realm}
            </span>
          </span>
        </div>
        <p className="text-text type-body">
          <b className="text-gold-bright">{realm.power}:</b> {realm.effect}
        </p>
        {benefiting !== undefined && (
          <>
            <p className="text-text-muted type-meta">
              {benefiting} {benefiting === 1 ? 'creatura' : 'creature'} del tuo Cielo ne{' '}
              {benefiting === 1 ? 'beneficia' : 'beneficiano'}
            </p>
            <span className="flex justify-end border-t border-line-soft pt-3">
              <Link
                to={PATHS.faction}
                className="hit-area relative shrink-0 text-gold-bright no-underline type-meta-strong hover:underline"
              >
                Le Fazioni ›
              </Link>
            </span>
          </>
        )}
      </div>
    </TilePanel>
  )
}
