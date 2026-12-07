package com.l9_anagrams.integration.engine.client;

import java.net.http.HttpTimeoutException;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.l9_anagrams.dto.deck.DeckResponse;
import com.l9_anagrams.enums.God;
import com.l9_anagrams.integration.engine.config.EngineProperties;
import com.l9_anagrams.integration.engine.dto.DeckSnapshot;
import com.l9_anagrams.integration.engine.dto.DeckValidationResult;
import com.l9_anagrams.integration.engine.dto.EngineDeckStatsRequest;
import com.l9_anagrams.integration.engine.dto.EngineDeckStatsResponse;
import com.l9_anagrams.integration.engine.dto.EngineDeckValidationRequest;
import com.l9_anagrams.integration.engine.dto.EngineDeckValidationResponse;
import com.l9_anagrams.integration.engine.dto.EngineGameRequest;
import com.l9_anagrams.integration.engine.dto.MatchParticipantSnapshot;
import com.l9_anagrams.integration.engine.exception.EngineClientException;
import com.l9_anagrams.integration.engine.mapper.EngineRequestMapper;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Client HTTP dell'engine di gioco: partite, validazione dei mazzi e bonus fissi delle carte.
 *
 * <p>
 * Non legge il database: il chiamante passa gli snapshot già completi. Ogni chiamata porta la
 * chiave {@code X-API-KEY} e ogni errore diventa un {@link EngineClientException}, che i servizi
 * traducono con {@link com.l9_anagrams.integration.engine.exception.EngineErrors}.
 */
@Component
public class EngineClient {
	private static final JsonMapper ERROR_MAPPER = JsonMapper.builder().build();

	private final RestClient restClient;
	private final EngineProperties properties;
	private final EngineRequestMapper requestMapper;

	public EngineClient(RestClient engineRestClient, EngineProperties properties, EngineRequestMapper requestMapper) {
		this.restClient = engineRestClient;
		this.properties = properties;
		this.requestMapper = requestMapper;
	}

	/**
	 * Gioca una partita e restituisce il JSON dell'engine così com'è: esito, seed effettivo e log.
	 *
	 * <p>
	 * L'ordine degli argomenti decide chi è {@code PLAYER1} e {@code PLAYER2}, anche negli errori di
	 * mazzo non valido. Con lo stesso seed la partita si ripete uguale; senza, lo sceglie l'engine.
	 *
	 * @param player1 il primo giocatore, con il Dio e il mazzo scelto
	 * @param player2 il secondo giocatore, con il Dio e il mazzo scelto
	 * @param seed    vuoto per lasciarlo scegliere all'engine
	 * @throws EngineClientException se manca la chiave API, l'engine non risponde, va in timeout o
	 *                               rifiuta un mazzo ({@code 400} con il giocatore coinvolto)
	 */
	public JsonNode playMatch(
			MatchParticipantSnapshot player1,
			MatchParticipantSnapshot player2,
			Optional<Long> seed) {
		EngineGameRequest request = requestMapper.toEngineRequest(player1, player2, seed);
		return post("/api/play-game", request, JsonNode.class);
	}

	/**
	 * Esito ufficiale delle regole di un mazzo (V2, V3, V4, V8).
	 *
	 * <p>
	 * Il mazzo può essere una bozza: l'engine risponde sempre con l'elenco dei problemi.
	 * Il Dio non si invia, perché non fa parte del mazzo.
	 *
	 * @return esito con problemi ed equilibrio degli elementi, nel vocabolario del backend
	 * @throws EngineClientException se manca la chiave API, l'engine non risponde, va in timeout o la
	 *                               risposta non è quella attesa
	 */
	public DeckValidationResult validateDeck(DeckSnapshot deck) {
		EngineDeckValidationRequest request = requestMapper.toEngineDeckRequest(deck);
		EngineDeckValidationResponse response = post("/api/validate-deck", request,
				EngineDeckValidationResponse.class);
		return requestMapper.toDeckValidationResult(response);
	}

	/**
	 * Bonus fissi delle carte (elemento, Dio, Ascendente, Casa I), con le stesse abilità della partita.
	 *
	 * <p>
	 * Le carte non devono formare un mazzo valido: si usano anche per le candidate di uno slot.
	 *
	 * @param god il Dio della Fazione; {@code null} se il giocatore non l'ha ancora scelta
	 * @return le statistiche, una per carta, nello stesso ordine di {@code deck.cards()}
	 * @throws EngineClientException se l'engine non risponde o la risposta non è quella attesa
	 */
	public List<DeckResponse.EffectiveStats> deckStats(God god, DeckSnapshot deck) {
		EngineDeckStatsRequest request = requestMapper.toEngineStatsRequest(god, deck);
		EngineDeckStatsResponse response = post("/api/deck-stats", request, EngineDeckStatsResponse.class);
		try {
			return requestMapper.toEffectiveStats(response, deck.cards().size());
		} catch (RuntimeException exception) {
			throw new EngineClientException(HttpStatus.BAD_GATEWAY, null,
					"Engine returned an invalid deck stats response");
		}
	}

	/** POST all'engine con la chiave API; traduce ogni errore in {@link EngineClientException}. */
	private <T> T post(String uri, Object body, Class<T> responseType) {
		if (properties.apiKey() == null || properties.apiKey().isBlank()) {
			throw new EngineClientException(HttpStatus.SERVICE_UNAVAILABLE, null,
					"Engine API key is not configured");
		}

		try {
			T result = restClient.post()
					.uri(uri)
					.header("X-API-KEY", properties.apiKey())
					.contentType(MediaType.APPLICATION_JSON)
					.body(body)
					.retrieve()
					.body(responseType);
			if (result == null) {
				throw new EngineClientException(HttpStatus.BAD_GATEWAY, null,
						"Engine returned an empty response");
			}
			return result;
		} catch (RestClientResponseException exception) {
			throw mapResponseException(exception);
		} catch (ResourceAccessException exception) {
			if (hasTimeoutCause(exception)) {
				throw new EngineClientException(HttpStatus.GATEWAY_TIMEOUT, null,
						"Engine request timed out");
			}
			throw new EngineClientException(HttpStatus.SERVICE_UNAVAILABLE, null,
					"Engine is unavailable");
		} catch (RestClientException exception) {
			// Ad esempio un corpo che non si legge come il tipo atteso
			throw new EngineClientException(HttpStatus.BAD_GATEWAY, null,
					"Engine returned an unreadable response");
		}
	}

	/**
	 * Solo il {@code 400} con {@code player} e {@code message} è un mazzo rifiutato; ogni altra
	 * risposta inattesa diventa {@code 502}.
	 */
	private EngineClientException mapResponseException(RestClientResponseException exception) {
		int status = exception.getStatusCode().value();
		if (status == HttpStatus.SERVICE_UNAVAILABLE.value()) {
			return new EngineClientException(HttpStatus.SERVICE_UNAVAILABLE, null, "Engine is unavailable");
		}
		if (status == HttpStatus.GATEWAY_TIMEOUT.value()) {
			return new EngineClientException(HttpStatus.GATEWAY_TIMEOUT, null, "Engine request timed out");
		}
		if (status == HttpStatus.BAD_REQUEST.value()) {
			try {
				JsonNode body = ERROR_MAPPER.readTree(exception.getResponseBodyAsString());
				JsonNode playerNode = body.get("player");
				JsonNode messageNode = body.get("message");
				if (playerNode != null && messageNode != null) {
					return new EngineClientException(HttpStatus.BAD_REQUEST, playerNode.asString(),
							messageNode.asString());
				}
			} catch (RuntimeException ignored) {
				return new EngineClientException(HttpStatus.BAD_GATEWAY, null,
						"Engine returned an invalid deck error response");
			}
			return new EngineClientException(HttpStatus.BAD_GATEWAY, null,
					"Engine returned an invalid deck error response");
		}
		return new EngineClientException(HttpStatus.BAD_GATEWAY, null,
				"Engine returned an unexpected HTTP status: " + exception.getStatusCode().value());
	}

	private boolean hasTimeoutCause(Throwable throwable) {
		for (Throwable cause = throwable; cause != null; cause = cause.getCause()) {
			if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
				return true;
			}
		}
		return false;
	}
}