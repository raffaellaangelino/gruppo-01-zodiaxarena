import type { CardType } from '@/domain/game'
import { toCardDefinition, type CardDefinitionDto } from '@/features/cards/dto'
import type { CardDefinition } from '@/features/cards/types'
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
