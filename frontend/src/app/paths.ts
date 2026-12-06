/** Percorsi dell'applicazione: un solo posto, mai stringhe sparse nel codice. */
export const PATHS = {
  /** Backoffice (solo admin): catalogo delle Creature, degli Ascendenti, una carta. */
  backoffice: '/admin/carte',
  backofficeAscendants: '/admin/ascendenti',
  backofficeCard: '/admin/carte/:cardId',
  backofficeNewCard: '/admin/carte/nuova',
  backofficePacks: '/admin/pacchetti',
  backofficePack: '/admin/pacchetti/:packId',
  backofficeNewPack: '/admin/pacchetti/nuovo',
  backofficeMissions: '/admin/missioni',
  backofficeMission: '/admin/missioni/:missionId',
  backofficeNewMission: '/admin/missioni/nuova',
  backofficeAdmins: '/admin/amministratori',
  home: '/',
  login: '/accedi',
  register: '/registrati',
  /** Chiedere il link per una password nuova. */
  forgotPassword: '/recupera-password',
  /**
   * Scegliere la password nuova: è il link dell'email del backend
   * (`{FRONTEND_BASE_URL}/reset-password?token=…`), quindi il percorso lo decide lui.
   */
  resetPassword: '/reset-password',
  welcomeFaction: '/benvenuto/fazione',
  guide: '/guida',
  /** Regolamento pubblico (S14): la Guida per chi non è ancora entrato, aperta dalla landing. */
  rules: '/regolamento',
  privacy: '/privacy',
  /** La stessa informativa dentro il gioco (da Impostazioni). */
  gamePrivacy: '/impostazioni/privacy',
  collection: '/collezione',
  deck: '/collezione/cielo',
  challenges: '/sfide',
  challengesSent: '/sfide/inviate',
  challengesHistory: '/sfide/storico',
  newChallenge: '/sfide/nuova',
  /** Modello del percorso: per un link usare {@link playChallengePath}. */
  playChallenge: '/sfide/:challengeId/gioca',
  /** Modello del percorso: per un link usare {@link matchPath}. */
  match: '/partite/:matchId',
  /** Modello del percorso: per un link usare {@link matchVerdictPath}. */
  matchVerdict: '/partite/:matchId/verdetto',
  trades: '/scambi',
  tradesSent: '/scambi/inviati',
  tradesClosed: '/scambi/conclusi',
  newTrade: '/scambi/nuovo',
  shop: '/negozio',
  /** Modello del percorso: per un link usare {@link packOpeningPath}. */
  packOpening: '/negozio/apertura/:openingId',
  missions: '/missioni',
  /** Amici. `/gruppi` era l'indirizzo vecchio: porta qui. */
  friends: '/amici',
  groups: '/gruppi',
  faction: '/fazione',
  profile: '/profilo',
  /** Modello del percorso: per un link usare {@link playerProfilePath}. */
  playerProfile: '/giocatore/:nickname',
  settings: '/impostazioni',
  notifications: '/notifiche',
} as const

/**
 * Nuova sfida, con l'avversario già scelto se arriva da "Sfida" in una lista.
 *
 * @param opponentId Avversario da proporre.
 * @returns Il percorso.
 */
export function newChallengePath(opponentId?: number): string {
  return opponentId ? `${PATHS.newChallenge}?avversario=${opponentId}` : PATHS.newChallenge
}

/**
 * Scambi ricevuti con una proposta già aperta (da "Rispondi" nella Home o in una notifica).
 *
 * @param tradeId Proposta da aprire.
 * @returns Il percorso.
 */
export function tradeProposalPath(tradeId: number): string {
  return `${PATHS.trades}?proposta=${tradeId}`
}

/**
 * Il tuo Cielo con una carta già messa nella sua casella, da salvare (da "Usa nel Cielo" nel
 * dettaglio della carta).
 *
 * @param cardId Carta del catalogo da usare.
 * @returns Il percorso.
 */
export function skyWithCardPath(cardId: number): string {
  return `${PATHS.deck}?carta=${cardId}`
}

/**
 * Nuovo scambio (tavolo dello scambio), con il giocatore già scelto se si arriva da "Proponi".
 *
 * @param playerId Con chi scambiare.
 * @returns Il percorso.
 */
export function newTradePath(playerId?: number): string {
  return playerId ? `${PATHS.newTrade}?con=${playerId}` : PATHS.newTrade
}

/**
 * Accettare una sfida e giocarla (attesa "Cloto fila…", poi il risultato).
 *
 * @param challengeId Sfida ricevuta.
 * @returns Il percorso.
 */
export function playChallengePath(challengeId: number): string {
  return `/sfide/${challengeId}/gioca`
}

/**
 * Una partita giocata: Verdetto e Rotolo.
 *
 * @param matchId Partita.
 * @returns Il percorso.
 */
export function matchPath(matchId: number): string {
  return `/partite/${matchId}`
}

/**
 * Il Verdetto di una partita.
 *
 * @param matchId Partita.
 * @returns Il percorso.
 */
export function matchVerdictPath(matchId: number): string {
  return `/partite/${matchId}/verdetto`
}

/**
 * L'apertura di un pacchetto (rivelazione e riepilogo).
 *
 * @param openingId Apertura.
 * @param packCode Pacchetto aperto: la risposta del backend non lo dice, e senza la pagina non sa
 *   nome e prezzo per "Aprine un altro". Sta nell'indirizzo, così resta anche ricaricando.
 * @returns Il percorso.
 */
export function packOpeningPath(openingId: number, packCode?: string): string {
  const base = `/negozio/apertura/${openingId}`
  return packCode ? `${base}?pacchetto=${encodeURIComponent(packCode)}` : base
}

/**
 * Profilo pubblico di un giocatore (S17, `/giocatore/:nickname`).
 *
 * @param nickname Nickname del giocatore.
 * @returns Il percorso.
 */
export function playerProfilePath(nickname: string): string {
  return `/giocatore/${encodeURIComponent(nickname)}`
}

/**
 * Una carta nel backoffice.
 *
 * @param cardId Carta del catalogo.
 * @returns Il percorso.
 */
export function backofficeCardPath(cardId: number): string {
  return PATHS.backofficeCard.replace(':cardId', String(cardId))
}

/**
 * Un pacchetto nel backoffice.
 *
 * @param packId Pacchetto.
 * @returns Il percorso.
 */
export function backofficePackPath(packId: number): string {
  return PATHS.backofficePack.replace(':packId', String(packId))
}

/**
 * Una missione nel backoffice.
 *
 * @param missionId Missione.
 * @returns Il percorso.
 */
export function backofficeMissionPath(missionId: number): string {
  return PATHS.backofficeMission.replace(':missionId', String(missionId))
}
