import type { Mission, MissionsBoard } from '@/features/missions/api'
import { daysFromNow } from '@/mocks/time'

const m = (id: number, title: string, done: number, total: number, reward: number): Mission => ({
  id,
  title,
  progress: { done, total },
  reward,
  completed: done >= total,
})

/**
 * Bacheca delle missioni di esempio, con le missioni che il backend ha nei suoi dati iniziali
 * (`data.sql`) e qualche progresso.
 *
 * @returns La bacheca.
 */
export function missionsMock(): MissionsBoard {
  return {
    daily: {
      renewsAt: daysFromNow(0.25),
      items: [
        m(1, 'Gioca 3 sfide', 3, 3, 5),
        m(2, 'Vinci 1 sfida', 1, 1, 5),
        m(3, 'Sconfiggi 10 creature', 6, 10, 3),
        m(4, 'Guarda 1 Rotolo', 0, 1, 2),
      ],
    },
    weekly: {
      renewsAt: daysFromNow(3),
      items: [
        m(5, 'Vinci 10 sfide', 4, 10, 20),
        m(6, 'Sfida 5 avversari diversi', 2, 5, 15),
        m(7, 'Vinci 3 sfide per KO', 1, 3, 15),
        m(8, 'Vinci 3 sfide ricevute', 0, 3, 10),
        m(9, 'Vinci 2 sfide in al massimo 10 round', 0, 2, 10),
        m(10, 'Infliggi 30 danni ai PV', 18, 30, 5),
      ],
    },
    special: {
      ...m(11, "Vinci 3 sfide con una carta dell'elemento della stagione", 1, 3, 30),
      ascendantOfSeason: 'SAGITTARIO',
      ascendantClaimed: false,
      renewsAt: daysFromNow(3),
    },
    monthly: { renewsAt: daysFromNow(20), items: [m(12, 'Vinci 20 sfide nel mese', 7, 20, 100)] },
    rewardedChallenges: { done: 3, total: 5 },
  }
}
