import type { CardType, Element } from '@/domain/game'
import { toCardDefinition, type CardDefinitionDto } from '@/features/cards/dto'
import type { CardDefinition } from '@/features/cards/types'
import type { SlotType, StarTier } from '@/features/shop/types'
import { request } from '@/lib/http'

/** Carta del catalogo vista dal backoffice: con numero, codice e gli id di segno e pianeta. */
interface BackofficeCardDefinitionDto extends CardDefinitionDto {
  /** Numero editoriale stampato ("005"). */
  number: string
  /** Codice stabile calcolato dal server. */
  code: string
}

/** Risposta del backoffice per una carta (`BackofficeCardDto`). */
interface BackofficeCardDto {
  id: number
  card: BackofficeCardDefinitionDto
  /** Falso se la carta è tolta dal catalogo (resta nelle collezioni e nello storico). */
  active: boolean
}

/** Una carta nel backoffice. */
export interface BackofficeCard {
  id: number
  /** La carta come la vede il gioco (nome, segno, pianeta, valori, illustrazione). */
  card: CardDefinition
  /** Numero editoriale ("005"). */
  number: string
  /** Nome del file dell'illustrazione (`za-005-sole-leone.png`). */
  imgId: string
  signId: number
  planetId: number | null
  active: boolean
}

/** Un segno o un pianeta con l'id del backend, per i selettori. */
export interface IdName {
  id: number
  name: string
}

/** Il catalogo del backoffice, con segni e pianeti ricavati dalle carte. */
export interface BackofficeCatalog {
  cards: BackofficeCard[]
  signs: IdName[]
  planets: IdName[]
}

/** Dati di una carta da salvare (`BackofficeCardCreateDto` / `UpdateDto`). */
export interface BackofficeCardInput {
  type: CardType
  /** Casa (`"I"`); `null` per gli Ascendenti. */
  house: string | null
  signId: number
  /** `null` per gli Ascendenti. */
  planetId: number | null
  imgId: string
  number: string
}

const toCard = (dto: BackofficeCardDto): BackofficeCard => ({
  id: dto.id,
  card: toCardDefinition(dto.card),
  number: dto.card.number,
  imgId: dto.card.imgId,
  signId: dto.card.sign.id,
  planetId: dto.card.planet?.id ?? null,
  active: dto.active,
})

/** Segni e pianeti distinti, nell'ordine dei loro id (quello del backend). */
function distinct(items: IdName[]): IdName[] {
  const byId = new Map(items.map((item) => [item.id, item]))
  return [...byId.values()].sort((a, b) => a.id - b.id)
}

/**
 * Tutte le carte, attive e tolte: `GET /api/backoffice/cards`. Segni e pianeti (con il loro id,
 * che serve per salvare) si ricavano dalle carte: il catalogo li contiene tutti.
 *
 * @param signal Per annullare.
 * @returns Le carte, i segni e i pianeti.
 * @throws {ApiError} 404 se il giocatore non è admin.
 */
export async function fetchBackofficeCards(signal?: AbortSignal): Promise<BackofficeCatalog> {
  const dtos = await request<BackofficeCardDto[]>('/backoffice/cards', { signal })
  return {
    cards: dtos.map(toCard),
    signs: distinct(dtos.map((d) => ({ id: d.card.sign.id, name: d.card.sign.name }))),
    planets: distinct(
      dtos.flatMap((d) =>
        d.card.planet ? [{ id: d.card.planet.id, name: d.card.planet.name }] : [],
      ),
    ),
  }
}

/**
 * Crea una carta: `POST /api/backoffice/cards`.
 *
 * @throws {ApiError} 409 `CARD_DEFINITION_ALREADY_EXISTS`, 409 `INVALID_CARD_DEFINITION`.
 */
export async function createBackofficeCard(input: BackofficeCardInput): Promise<BackofficeCard> {
  return toCard(
    await request<BackofficeCardDto>('/backoffice/cards', { method: 'POST', body: input }),
  )
}

/**
 * Modifica una carta: `PUT /api/backoffice/cards/{id}`.
 *
 * @throws {ApiError} 409 `CARD_DEFINITION_ALREADY_EXISTS`, 409 `INVALID_CARD_DEFINITION`.
 */
export async function updateBackofficeCard(
  id: number,
  input: BackofficeCardInput,
): Promise<BackofficeCard> {
  return toCard(
    await request<BackofficeCardDto>(`/backoffice/cards/${id}`, { method: 'PUT', body: input }),
  )
}

/**
 * Toglie una carta dal catalogo (resta nelle collezioni e nello storico):
 * `DELETE /api/backoffice/cards/{id}`.
 *
 * @throws {ApiError} 409 `CARD_REQUIRED_BY_GAME` se il gioco ne ha bisogno.
 */
export async function deactivateBackofficeCard(id: number): Promise<void> {
  await request<unknown>(`/backoffice/cards/${id}`, { method: 'DELETE' })
}

/** Rimette una carta nel catalogo: `POST /api/backoffice/cards/{id}/restore`. */
export async function restoreBackofficeCard(id: number): Promise<void> {
  await request<unknown>(`/backoffice/cards/${id}/restore`, { method: 'POST' })
}

/** Un pacchetto come lo manda il backoffice (`BackofficePackDto`). */
export interface BackofficePack {
  id: number
  code: string
  name: string
  /** Una riga sotto il nome nel Negozio ("Il pacchetto di tutti i giorni"). */
  role: string | null
  price: number
  purchaseLimit: 'NONE' | 'ONCE_PER_LUNAR_CYCLE'
  /** Da quando è in vendita; `null` = subito. */
  releasedAt: string | null
  /** Falso se è ritirato dal Negozio. */
  active: boolean
  /** Posizione nel Negozio. */
  sortOrder: number
  slots: { slotNumber: number; slotType: SlotType }[]
  /** Probabilità della Stella, da 0 a 1 (somma 1). */
  starOdds: { rarity: StarTier; probability: number }[]
}

/** Dati di un pacchetto da salvare (uguali alla risposta, senza id). */
export type BackofficePackInput = Omit<BackofficePack, 'id'>

/**
 * Tutti i pacchetti, in vendita e ritirati: `GET /api/backoffice/packs`.
 *
 * @throws {ApiError} 404 se il giocatore non è admin.
 */
export function fetchBackofficePacks(signal?: AbortSignal): Promise<BackofficePack[]> {
  return request<BackofficePack[]>('/backoffice/packs', { signal })
}

/**
 * Crea o modifica un pacchetto (`POST` / `PUT /api/backoffice/packs[/{id}]`); la modifica
 * sostituisce slot e probabilità.
 *
 * @throws {ApiError} 409 `PACK_CODE_TAKEN`, 409 `INVALID_PACK_CONFIGURATION`.
 */
export function saveBackofficePack(
  id: number | null,
  input: BackofficePackInput,
): Promise<BackofficePack> {
  return id === null
    ? request<BackofficePack>('/backoffice/packs', { method: 'POST', body: input })
    : request<BackofficePack>(`/backoffice/packs/${id}`, { method: 'PUT', body: input })
}

/** Ritira un pacchetto dal Negozio (resta lo storico): `POST /api/backoffice/packs/{id}/retire`. */
export async function retireBackofficePack(id: number): Promise<void> {
  await request<unknown>(`/backoffice/packs/${id}/retire`, { method: 'POST' })
}

/** Rimette in vendita un pacchetto ritirato: `POST /api/backoffice/packs/{id}/restore`. */
export async function restoreBackofficePack(id: number): Promise<void> {
  await request<unknown>(`/backoffice/packs/${id}/restore`, { method: 'POST' })
}

/**
 * Elimina un pacchetto mai aperto: `DELETE /api/backoffice/packs/{id}`.
 *
 * @throws {ApiError} 409 `CONFLICT` se qualcuno l'ha già aperto (allora si ritira).
 */
export async function deleteBackofficePack(id: number): Promise<void> {
  await request<unknown>(`/backoffice/packs/${id}`, { method: 'DELETE' })
}

/** Periodi delle missioni (`MissionPeriod`). */
export type MissionPeriod = 'DAILY' | 'WEEKLY' | 'SPECIAL_WEEKLY' | 'MONTHLY'

/** Tipi di missione (`MissionType`): cosa conta l'avanzamento. */
export type MissionType =
  | 'PLAY_CHALLENGES'
  | 'WIN_CHALLENGES'
  | 'WIN_AS_CHALLENGED'
  | 'DISTINCT_OPPONENTS'
  | 'WIN_BY_KO'
  | 'WIN_WITHIN_ROUNDS'
  | 'WIN_WITH_MARGIN'
  | 'DEFEAT_CREATURES'
  | 'DEAL_PV_DAMAGE'
  | 'WIN_WITH_ELEMENT'
  | 'WIN_WITH_SEASON_ELEMENT'
  | 'WATCH_REPLAYS'

/** Una missione come la manda il backoffice (`MissionDefinitionDto`). */
export interface BackofficeMission {
  id: number
  code: string
  /** Il testo che vedono i giocatori. */
  title: string
  period: MissionPeriod
  type: MissionType
  /** Solo per `WIN_WITHIN_ROUNDS`. */
  maxRounds: number | null
  /** Solo per `WIN_WITH_MARGIN`: PV rimasti almeno. */
  minPv: number | null
  /** Solo per `WIN_WITH_ELEMENT`. */
  element: Element | null
  target: number
  reward: number
  active: boolean
  /** `AAAA-MM-GG`; `null` = nessun limite. */
  validFrom: string | null
  validTo: string | null
  sortOrder: number
}

/** Dati di una missione nuova (`MissionCreateRequestDto`). */
export type BackofficeMissionInput = Omit<BackofficeMission, 'id'>

/** Cosa si può cambiare dopo (`MissionUpdateRequestDto`): un campo assente resta com'è. */
export interface BackofficeMissionPatch {
  active?: boolean
  validFrom?: string | null
  validTo?: string | null
}

/**
 * Tutte le missioni, attive e spente: `GET /api/backoffice/missions`.
 *
 * @throws {ApiError} 404 se il giocatore non è admin.
 */
export function fetchBackofficeMissions(signal?: AbortSignal): Promise<BackofficeMission[]> {
  return request<BackofficeMission[]>('/backoffice/missions', { signal })
}

/**
 * Crea una missione: `POST /api/backoffice/missions`. Tipo, obiettivo e ricompensa poi non cambiano.
 *
 * @throws {ApiError} 400 `VALIDATION_ERROR` (parametri del tipo, date), 409 `CONFLICT` (codice già usato).
 */
export function createBackofficeMission(input: BackofficeMissionInput): Promise<BackofficeMission> {
  return request<BackofficeMission>('/backoffice/missions', { method: 'POST', body: input })
}

/**
 * Accende o spegne una missione o ne cambia le date: `PATCH /api/backoffice/missions/{id}`.
 *
 * @throws {ApiError} 400 se la fine è prima dell'inizio.
 */
export function updateBackofficeMission(
  id: number,
  patch: BackofficeMissionPatch,
): Promise<BackofficeMission> {
  return request<BackofficeMission>(`/backoffice/missions/${id}`, { method: 'PATCH', body: patch })
}

/** Dati del nuovo amministratore (`AdminUserCreateRequestDto`), come nella registrazione. */
export interface AdminUserInput {
  email: string
  password: string
  nickName: string
  /** `AAAA-MM-GG`. */
  birthDate: string
}

/** Amministratore creato (`AdminUserCreatedDto`): è anche un giocatore. */
export interface AdminUserCreated {
  email: string
  nickName: string
  /** Il Dio proposto dal segno: lo sceglierà (o cambierà) al primo accesso. */
  proposedFaction: string | null
}

/**
 * Crea un account amministratore con il suo giocatore: `POST /api/backoffice/admin-users`.
 *
 * @throws {ApiError} 409 `EMAIL_TAKEN` / `NICKNAME_TAKEN`, 400 per dati non validi.
 */
export function createAdminUser(input: AdminUserInput): Promise<AdminUserCreated> {
  return request<AdminUserCreated>('/backoffice/admin-users', { method: 'POST', body: input })
}
