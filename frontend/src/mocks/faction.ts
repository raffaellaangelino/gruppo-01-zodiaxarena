import type { FactionInfo, MyFaction } from '@/features/player/faction'
import { daysFromNow } from '@/mocks/time'

/** I quattro Dei della fase 1 con i bonus del backend. */
export function factionsMock(): FactionInfo[] {
  return [
    { god: 'EFESTO', element: 'FIRE', atkBonus: 2, defBonus: 0 },
    { god: 'POSEIDONE', element: 'WATER', atkBonus: 0, defBonus: 3 },
    { god: 'DEMETRA', element: 'EARTH', atkBonus: 1, defBonus: 1 },
    { god: 'ERA', element: 'AIR', atkBonus: 1, defBonus: 1 },
  ]
}

/** Lyra delle tavole con Efesto, a finestra aperta per altri 2 giorni (tavola Fazione). */
export function myFactionMock(): MyFaction {
  return {
    current: { god: 'EFESTO', element: 'FIRE' },
    window: { open: true, opensAt: daysFromNow(-1), closesAt: daysFromNow(2) },
    changedThisCycle: false,
    deckImpact: [
      {
        deckId: 1,
        name: 'Cielo di Fuoco',
        creatures: { EFESTO: 3, POSEIDONE: 1, DEMETRA: 2, ERA: 1 },
      },
    ],
  }
}
