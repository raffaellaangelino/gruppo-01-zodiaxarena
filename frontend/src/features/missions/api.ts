import { shouldUseMocks } from '@/config/env'
import { request } from '@/lib/http'
import { mockResponse } from '@/mocks/mockResponse'
import { missionsMock } from '@/mocks/missions'

/** Avanzamento: fatto su totale. */
export interface MissionProgress {
  done: number
  total: number
}

/** Una missione del periodo (contratto API §12). */
export interface Mission {
  id: number
  title: string
  progress: MissionProgress
  /** Crediti accreditati da soli al completamento. */
  reward: number
  completed: boolean
}

/** Le missioni di un periodo: giorno, settimana o mese. */
export interface MissionPeriod {
  /** Quando il periodo finisce e i progressi ripartono da zero. */
  renewsAt: string
  items: Mission[]
}

/** La sfida speciale della settimana: crediti e, una volta per stagione, l'Ascendente. */
export interface SpecialMission extends Mission {
  /** Segno della stagione zodiacale (es. `SAGITTARIO`): il suo Ascendente è il premio. */
  ascendantOfSeason: string | null
  /** L'Ascendente di questa stagione è già stato ricevuto. */
  ascendantClaimed: boolean
  renewsAt: string
}

/** Risposta di `GET /api/missions`. */
export interface MissionsBoard {
  daily: MissionPeriod
  weekly: MissionPeriod
  special: SpecialMission | null
  monthly: MissionPeriod | null
  /** Sfide premiate oggi, sul limite del giorno: solo queste fanno avanzare le missioni. */
  rewardedChallenges: MissionProgress
}

/**
 * Le missioni del giocatore con i progressi: `GET /api/missions`. I crediti si accreditano da
 * soli, non c'è niente da riscuotere.
 *
 * @param signal Per annullare.
 * @returns La bacheca delle missioni.
 */
export function fetchMissions(signal?: AbortSignal): Promise<MissionsBoard> {
  if (shouldUseMocks()) return mockResponse(missionsMock(), signal)
  return request<MissionsBoard>('/missions', { signal })
}
