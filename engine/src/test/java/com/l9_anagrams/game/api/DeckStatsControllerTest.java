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
import org.springframework.test.web.servlet.RequestBuilder;

@SpringBootTest(properties = "zodiax.api-key=" + DeckStatsControllerTest.API_KEY)
@AutoConfigureMockMvc
class DeckStatsControllerTest {
	static final String API_KEY = "test-api-key";

	private static final String BODY = """
			{
			  "god": "EFESTO",
			  "ascendant": {"sign":{"name":"Leone","element":"FUOCO","attack":12,"defense":8}},
			  "cards": [
			    {"sign":{"name":"Leone","element":"FUOCO","attack":12,"defense":8},"planet":{"name":"Sole","attackBonus":9,"defenseBonus":8},"house":"I"},
			    {"sign":{"name":"Gemelli","element":"ARIA","attack":10,"defense":10},"planet":{"name":"Venere","attackBonus":0,"defenseBonus":2},"house":"I"}
			  ]
			}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void returnsContributionsPerCardInRequestOrder() throws Exception {
		mockMvc.perform(stats(BODY, API_KEY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cards.length()").value(2))
				.andExpect(jsonPath("$.cards[0].atk[0].source").value("SIGN_BASE"))
				.andExpect(jsonPath("$.cards[0].atk[0].delta").value(12))
				.andExpect(jsonPath("$.cards[0].atk[3].source").value("GOD"))
				.andExpect(jsonPath("$.cards[0].atk[4].source").value("ASCENDANT"))
				.andExpect(jsonPath("$.cards[0].def[2].source").value("HOUSE_I"))
				.andExpect(jsonPath("$.cards[1].atk[0].source").value("AIR_ROLL"))
				.andExpect(jsonPath("$.cards[1].atk[0].delta").isEmpty());
	}

	@Test
	void godAndAscendantAreOptional() throws Exception {
		mockMvc.perform(stats("{\"cards\":[]}", API_KEY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cards").isEmpty());
	}

	@Test
	void requestWithoutApiKeyIsRejected() throws Exception {
		mockMvc.perform(stats(BODY, null))
				.andExpect(status().isUnauthorized());
	}

	private static RequestBuilder stats(String body, String apiKey) {
		var request = post("/api/deck-stats")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body);
		if (apiKey != null) {
			request.header("X-API-KEY", apiKey);
		}
		return request;
	}
}
