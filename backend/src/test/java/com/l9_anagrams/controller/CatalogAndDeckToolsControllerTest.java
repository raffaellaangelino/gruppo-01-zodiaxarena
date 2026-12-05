package com.l9_anagrams.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.l9_anagrams.auth.config.JwtProperties;
import com.l9_anagrams.auth.config.SecurityConfig;
import com.l9_anagrams.auth.jwt.AuthCookies;
import com.l9_anagrams.auth.jwt.JwtAuthFilter;
import com.l9_anagrams.auth.jwt.JwtService;
import com.l9_anagrams.auth.userdetails.AppUserPrincipal;
import com.l9_anagrams.dto.CardDetailDto;
import com.l9_anagrams.dto.CollectionSeenRequestDto;
import com.l9_anagrams.dto.deck.DeckCandidatesResponse;
import com.l9_anagrams.dto.deck.DeckCandidatesResponse.Candidate;
import com.l9_anagrams.dto.deck.DeckResponse.DeckProblem;
import com.l9_anagrams.dto.deck.DeckValidateResponse;
import com.l9_anagrams.entity.DeckSlot;
import com.l9_anagrams.entity.SignType;
import com.l9_anagrams.exception.ApiErrorCode;
import com.l9_anagrams.exception.ApiException;
import com.l9_anagrams.service.CardDefinitionService;
import com.l9_anagrams.service.DeckService;
import com.l9_anagrams.service.PlayerCardService;

/** Percorsi, codici HTTP e controlli di forma di B15 (seen) e B16 (dettaglio, candidate, validate). */
@WebMvcTest(controllers = { CollectionController.class, CardDefinitionController.class, DeckController.class })
@EnableConfigurationProperties(JwtProperties.class)
@Import({ SecurityConfig.class, JwtAuthFilter.class, JwtService.class, AuthCookies.class })
class CatalogAndDeckToolsControllerTest {
	private static final String EMAIL = "player@example.com";
	private static final long USER_ID = 2L;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JwtService jwtService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	@MockitoBean
	private PlayerCardService playerCardService;

	@MockitoBean
	private CardDefinitionService cardDefinitionService;

	@MockitoBean
	private DeckService deckService;

	private final AppUserPrincipal user = new AppUserPrincipal(
			USER_ID, EMAIL, "hash", List.of(new SimpleGrantedAuthority("ROLE_USER")));

	@BeforeEach
	void setUp() {
		when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(user);
	}

	// --- POST /api/collection/seen ------------------------------------------------------

	@Test
	void seenAnswersNoContent() throws Exception {
		mvc.perform(json(post("/api/collection/seen"), "{\"cardIds\":[9,12,9]}"))
				.andExpect(status().isNoContent());

		verify(playerCardService).markSeen(USER_ID, new CollectionSeenRequestDto(List.of(9L, 12L, 9L)));
	}

	@Test
	void seenWithAnEmptyListIsAccepted() throws Exception {
		mvc.perform(json(post("/api/collection/seen"), "{\"cardIds\":[]}"))
				.andExpect(status().isNoContent());
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"cardIds\":null}", "{\"cardIds\":[9,null]}", "{\"cardIds\":[0]}",
			"{\"cardIds\":[-3]}" })
	void seenWithInvalidInputIsValidationError(String body) throws Exception {
		mvc.perform(json(post("/api/collection/seen"), body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

		verify(playerCardService, never()).markSeen(anyLong(), any());
	}

	@Test
	void seenWithTooManyIdsIsValidationError() throws Exception {
		StringBuilder ids = new StringBuilder();
		for (int i = 1; i <= CollectionSeenRequestDto.MAX_CARDS + 1; i++) {
			ids.append(i == 1 ? "" : ",").append(i);
		}
		mvc.perform(json(post("/api/collection/seen"), "{\"cardIds\":[" + ids + "]}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void seenRequiresAuthentication() throws Exception {
		mvc.perform(post("/api/collection/seen").contentType(MediaType.APPLICATION_JSON).content("{\"cardIds\":[9]}"))
				.andExpect(status().isUnauthorized());
	}

	// --- GET /api/cards/{id}/detail ------------------------------------------------------

	@Test
	void cardDetailIsServedForTheAuthenticatedPlayer() throws Exception {
		when(cardDefinitionService.getDetail(USER_ID, 9L)).thenReturn(new CardDetailDto(null, null,
				new CardDetailDto.Element(SignType.EARTH, SignType.WATER, "FIRE_ATK_1"),
				new CardDetailDto.Owned(2, true, 1, 60),
				new CardDetailDto.HowToObtain(List.of("COSTELLAZIONE"), 0.08)));

		mvc.perform(get("/api/cards/9/detail").header(HttpHeaders.AUTHORIZATION, bearer()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.element.beats").value("EARTH"))
				.andExpect(jsonPath("$.owned.recyclableCopies").value(1))
				.andExpect(jsonPath("$.howToObtain.starOdds").value(0.08));
	}

	// --- POST /api/decks/validate --------------------------------------------------------

	@Test
	void validateReturnsTheOfficialResult() throws Exception {
		when(deckService.validateDraft(eq(EMAIL), any())).thenReturn(new DeckValidateResponse(false,
				List.of(new DeckProblem("V1", "FACTION_MISSING", null, null),
						new DeckProblem("V8", "ELEMENT_MISSING", SignType.EARTH, null)),
				balance()));

		mvc.perform(json(post("/api/decks/validate"), "{\"name\":\"Cielo\",\"slots\":{\"SOLE\":9}}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.valid").value(false))
				.andExpect(jsonPath("$.problems[0].rule").value("V1"))
				.andExpect(jsonPath("$.problems[1].element").value("EARTH"))
				.andExpect(jsonPath("$.elementBalance.FIRE").value(1));

		// Non passa dai metodi che salvano
		verify(deckService, never()).createDeck(anyString(), any());
		verify(deckService, never()).updateDeck(anyString(), anyLong(), any());
	}

	@Test
	void validatePropagatesEngineUnavailable() throws Exception {
		when(deckService.validateDraft(eq(EMAIL), any())).thenThrow(
				new ApiException(HttpStatus.SERVICE_UNAVAILABLE, ApiErrorCode.ENGINE_UNAVAILABLE, "down"));

		mvc.perform(json(post("/api/decks/validate"), "{\"name\":\"Cielo\",\"slots\":{}}"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("ENGINE_UNAVAILABLE"));
	}

	@Test
	void validateChecksTheShapeLikeSave() throws Exception {
		mvc.perform(json(post("/api/decks/validate"), "{\"slots\":{}}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	// --- GET /api/decks/{id}/candidates --------------------------------------------------

	@Test
	void candidatesPassSlotAndIncludeMissing() throws Exception {
		when(deckService.candidates(EMAIL, 7L, DeckSlot.GIOVE, true)).thenReturn(new DeckCandidatesResponse(
				DeckSlot.GIOVE, List.of(new Candidate(45L, false, null, null, balance(), List.of("V8")))));

		mvc.perform(get("/api/decks/7/candidates?slot=GIOVE&includeMissing=true")
				.header(HttpHeaders.AUTHORIZATION, bearer()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.slot").value("GIOVE"))
				.andExpect(jsonPath("$.items[0].cardId").value(45))
				.andExpect(jsonPath("$.items[0].owned").value(false))
				.andExpect(jsonPath("$.items[0].makesInvalid[0]").value("V8"))
				.andExpect(jsonPath("$.items[0].boosts").doesNotExist());
	}

	@Test
	void candidatesIncludeOnlyOwnedCardsByDefault() throws Exception {
		when(deckService.candidates(EMAIL, 7L, DeckSlot.ASCENDANT, false))
				.thenReturn(new DeckCandidatesResponse(DeckSlot.ASCENDANT, List.of()));

		mvc.perform(get("/api/decks/7/candidates?slot=ASCENDANT").header(HttpHeaders.AUTHORIZATION, bearer()))
				.andExpect(status().isOk());

		verify(deckService).candidates(EMAIL, 7L, DeckSlot.ASCENDANT, false);
	}

	@ParameterizedTest
	@ValueSource(strings = { "/api/decks/7/candidates", "/api/decks/7/candidates?slot=PLUTONE" })
	void candidatesWithoutAValidSlotAreBadRequest(String path) throws Exception {
		mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, bearer()))
				.andExpect(status().isBadRequest());

		verify(deckService, never()).candidates(anyString(), anyLong(), any(), anyBoolean());
	}

	// --- supporto -----------------------------------------------------------------------

	private String bearer() {
		return "Bearer " + jwtService.generateToken(user);
	}

	private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.header(HttpHeaders.AUTHORIZATION, bearer())
				.contentType(MediaType.APPLICATION_JSON)
				.content(body);
	}

	private static Map<SignType, Integer> balance() {
		Map<SignType, Integer> balance = new EnumMap<>(SignType.class);
		balance.put(SignType.FIRE, 1);
		balance.put(SignType.EARTH, 0);
		balance.put(SignType.AIR, 0);
		balance.put(SignType.WATER, 0);
		return balance;
	}
}
