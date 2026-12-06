import { Link } from 'react-router'
import { playerProfilePath } from '@/app/paths'

/**
 * Il nickname di un altro giocatore, che apre il suo profilo pubblico (S17). Ha l'aspetto del
 * nome nelle righe; al passaggio si accende d'oro e si sottolinea, come i collegamenti di testo.
 */
export function PlayerName({ nickname, className = '' }: { nickname: string; className?: string }) {
  return (
    <Link
      to={playerProfilePath(nickname)}
      className={`truncate text-text no-underline type-body-strong hover:text-gold-bright hover:underline ${className}`}
    >
      {nickname}
    </Link>
  )
}
