package com.l9_anagrams.game.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "zodiax.api-key=" + DeckValidationControllerTest.API_KEY)
@AutoConfigureMockMvc
class DeckValidationControllerTest {
	static final String API_KEY = "test-api-key";

	private static final String VALID_CARDS = """
			[
			  {"sign":{"name":"Cancro","element":"ACQUA","attack":5,"defense":5},"planet":{"name":"Sole","attackBonus":1,"defenseBonus":1},"house":"I"},
			  {"sign":{"name":"Pesci","element":"ACQUA","attack":5,"defense":5},"planet":{"name":"Luna","attackBonus":1,"defenseBonus":1},"house":"I"},
			  {"sign":{"name":"Ariete","element":"FUOCO","attack":5,"defense":5},"planet":{"name":"Marte","attackBonus":1,"defenseBonus":1},"house":"I"},
			  {"sign":{"name":"Leone","element":"FUOCO","attack":5,"defense":5},"planet":{"name":"Giove","attackBonus":1,"defenseBonus":1},"house":"I"},
			  {"sign":{"name":"Toro","element":"TERRA","attack":5,"defense":5},"planet":{"name":"Saturno","attackBonus":1,"defenseBonus":1},"house":"I"},
			  {"sign":{"name":"Vergine","element":"TERRA","attack":5,"defense":5},"planet":{"name":"Mercurio","attackBonus":1,"defenseBonus":1},"house":"I"},
			  {"sign":{"name":"Gemelli","element":"ARIA","attack":5,"defense":5},"planet":{"name":"Venere","attackBonus":1,"defenseBonus":1},"house":"I"}
			]
			""";
	private static final String ASCENDANT = """
			{"sign":{"name":"Leone","element":"FUOCO","attack":5,"defense":5}}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void validDeckReturnsOkWithoutProblems() throws Exception {
		mockMvc.perform(validate("{\"ascendant\":" + ASCENDANT + ",\"cards\":" + VALID_CARDS + "}", API_KEY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.valid").value(true))
				.andExpect(jsonPath("$.problems").isEmpty())
				.andExpect(jsonPath("$.elementBalance.ACQUA").value(2))
				.andExpect(jsonPath("$.elementBalance.FUOCO").value(2))
				.andExpect(jsonPath("$.elementBalance.TERRA").value(2))
				.andExpect(jsonPath("$.elementBalance.ARIA").value(1));
	}

	@Test
	void invalidDeckStillReturnsOkWithProblems() throws Exception {
		mockMvc.perform(validate("{\"cards\":" + VALID_CARDS + "}", API_KEY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.valid").value(false))
				.andExpect(jsonPath("$.problems.length()").value(1))
				.andExpect(jsonPath("$.problems[0].rule").value("V2"))
				.andExpect(jsonPath("$.problems[0].code").value("ASCENDANT_MISSING"))
				.andExpect(jsonPath("$.problems[0].element").doesNotExist())
				.andExpect(jsonPath("$.problems[0].planet").doesNotExist());
	}

	@Test
	void emptyDraftReportsPlanetAndElementFields() throws Exception {
		mockMvc.perform(validate("{}", API_KEY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.valid").value(false))
				.andExpect(jsonPath("$.problems[2].code").value("PLANET_MISSING"))
				.andExpect(jsonPath("$.problems[2].planet").value("SOLE"))
				.andExpect(jsonPath("$.problems[9].code").value("ELEMENT_MISSING"))
				.andExpect(jsonPath("$.problems[9].element").value("ACQUA"))
				.andExpect(jsonPath("$.elementBalance.ACQUA").value(0));
	}

	@Test
	void requestWithoutApiKeyIsRejected() throws Exception {
		mockMvc.perform(validate("{}", null))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void requestWithWrongApiKeyIsRejected() throws Exception {
		mockMvc.perform(validate("{}", "wrong-key"))
				.andExpect(status().isUnauthorized());
	}

	private static org.springframework.test.web.servlet.RequestBuilder validate(String body, String apiKey) {
		var request = post("/api/validate-deck")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body);
		if (apiKey != null) {
			request.header("X-API-KEY", apiKey);
		}
		return request;
	}
}
