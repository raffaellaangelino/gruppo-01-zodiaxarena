import type { GodCode } from '@/domain/game'
import { GOD_ELEMENT, toSignCode } from '@/domain/rules'
import type { Friend, FriendRequest, FriendRequestBox } from '@/features/friends/types'
import { request } from '@/lib/http'

/** Riferimento a un giocatore nelle richieste (`PlayerReferenceDto`). */
interface PlayerReferenceDto {
  id: number
  nickname: string
}

/** Risposta di `GET /api/friends/me`. */
interface FriendListDto {
  friends: {
    playerId: number
    nickname: string
    faction: GodCode | null
    sign: { name: string } | null
    friendsSince: string
  }[]
}

/** Risposta di `GET /api/friend-requests/me?box=`. */
interface FriendRequestListDto {
  requests: {
    id: number
    direction: FriendRequestBox
    requester: PlayerReferenceDto
    addressee: PlayerReferenceDto
    createdAt: string
  }[]
}

/**
 * I tuoi amici: `GET /api/friends/me`.
 *
 * @param signal Per annullare.
 * @returns Gli amici, in ordine di nome.
 */
export async function fetchFriends(signal?: AbortSignal): Promise<Friend[]> {
  const { friends } = await request<FriendListDto>('/friends/me', { signal })
  return friends
    .map((dto) => ({
      player: {
        id: dto.playerId,
        nickname: dto.nickname,
        faction: dto.faction ? { god: dto.faction, element: GOD_ELEMENT[dto.faction] } : null,
        faced: true,
      },
      sign: dto.sign ? toSignCode(dto.sign.name) : null,
      since: dto.friendsSince,
    }))
    .sort((a, b) => a.player.nickname.localeCompare(b.player.nickname, 'it'))
}

/**
 * Le richieste in attesa di una lista: `GET /api/friend-requests/me?box=`.
 *
 * @param box Ricevute o inviate.
 * @param signal Per annullare.
 * @returns Le richieste, dalla più recente.
 */
export async function fetchFriendRequests(
  box: FriendRequestBox,
  signal?: AbortSignal,
): Promise<FriendRequest[]> {
  const { requests } = await request<FriendRequestListDto>(`/friend-requests/me?box=${box}`, {
    signal,
  })
  return requests
    .map((dto) => {
      const other = box === 'RECEIVED' ? dto.requester : dto.addressee
      return {
        id: dto.id,
        box,
        other: { id: other.id, nickname: other.nickname, faction: null, faced: false },
        createdAt: dto.createdAt,
      }
    })
    .sort((a, b) => b.createdAt.localeCompare(a.createdAt))
}

/**
 * Chiede l'amicizia a un giocatore: `POST /api/friend-requests`. 409 se siete già amici o c'è già
 * una richiesta tra voi.
 *
 * @param playerId Il giocatore.
 */
export async function sendFriendRequest(playerId: number): Promise<void> {
  await request<unknown>('/friend-requests', { method: 'POST', body: { addresseeId: playerId } })
}

/** Accetta una richiesta ricevuta. 409 se non è più in attesa. */
export async function acceptFriendRequest(id: number): Promise<void> {
  await request<void>(`/friend-requests/${id}/accept`, { method: 'POST' })
}

/** Rifiuta una richiesta ricevuta (il backend la cancella). */
export async function declineFriendRequest(id: number): Promise<void> {
  await request<void>(`/friend-requests/${id}/decline`, { method: 'POST' })
}

/** Ritira una richiesta inviata (il backend la cancella). */
export async function withdrawFriendRequest(id: number): Promise<void> {
  await request<void>(`/friend-requests/${id}/withdraw`, { method: 'POST' })
}

/** Toglie un amico: `DELETE /api/friends/{playerId}`. */
export async function removeFriend(playerId: number): Promise<void> {
  await request<void>(`/friends/${playerId}`, { method: 'DELETE' })
}
