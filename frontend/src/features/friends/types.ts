import type { PlayerRef, SignCode } from '@/domain/game'

/** Un amico: il giocatore (con la Fazione, che tra amici si vede), il segno e da quando. */
export interface Friend {
  player: PlayerRef
  sign: SignCode | null
  /** Data in cui l'amicizia è stata accettata (come la manda il backend). */
  since: string
}

/** Le due liste delle richieste: quelle che hai ricevuto e quelle che hai mandato. */
export type FriendRequestBox = 'RECEIVED' | 'SENT'

/** Una richiesta d'amicizia in attesa, vista da chi la guarda. */
export interface FriendRequest {
  id: number
  box: FriendRequestBox
  /** L'altro giocatore: chi te l'ha mandata, o a chi l'hai mandata. */
  other: PlayerRef
  createdAt: string
}
