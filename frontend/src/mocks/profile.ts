import type { MyProfile, PublicProfile } from '@/features/player/profile'
import { daysFromNow } from '@/mocks/time'

/** Il tuo profilo di esempio (Lyra delle tavole): vetrina ancora da scegliere. */
export function myProfileMock(): MyProfile {
  return {
    nickname: 'Lyra',
    sign: 'LEONE',
    faction: { god: 'EFESTO', element: 'FIRE' },
    joinedAt: daysFromNow(-34),
    stats: { played: 19, wins: 12, losses: 6, draws: 1 },
    showcase: [],
    collection: { creatures: { done: 13, total: 84 }, ascendants: { done: 2, total: 12 } },
  }
}

/**
 * Profilo pubblico di esempio (Orione delle tavole), con il nickname chiesto.
 *
 * @param nickname Nickname chiesto.
 * @returns Il profilo.
 */
export function publicProfileMock(nickname: string): PublicProfile {
  return {
    id: 43,
    nickname,
    sign: 'CAPRICORNO',
    faction: { god: 'DEMETRA', element: 'EARTH' },
    faced: true,
    joinedAt: daysFromNow(-39),
    stats: { played: 27, wins: 15, losses: 11, draws: 1 },
    showcase: [],
    headToHead: { wins: 3, losses: 2, draws: 0 },
    pendingChallengeId: null,
    isMe: false,
  }
}
