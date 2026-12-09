package com.l9_anagrams.auth.ratelimit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.l9_anagrams.service.MutableClock;

class IpRateLimitFilterTest {
	private static final int LIMIT = 3;
	private static final Duration WINDOW = Duration.ofMinutes(1);

	private final MutableClock clock = new MutableClock(Instant.parse("2026-12-05T10:00:00Z"));
	private final IpRateLimitFilter filter = new IpRateLimitFilter("GET", IpRateLimitFilter.NICKNAME_AVAILABLE_PATH,
			LIMIT, WINDOW, clock);

	private static MockHttpServletRequest check(String ip) {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", IpRateLimitFilter.NICKNAME_AVAILABLE_PATH);
		request.setRequestURI(IpRateLimitFilter.NICKNAME_AVAILABLE_PATH);
		request.setParameter("nickname", "Lyra");
		request.setRemoteAddr(ip);
		return request;
	}

	private MockHttpServletResponse call(MockHttpServletRequest request, boolean[] passed) throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();
		MockFilterChain chain = new MockFilterChain();
		filter.doFilter(request, response, chain);
		passed[0] = chain.getRequest() != null;
		return response;
	}

	private boolean passes(MockHttpServletRequest request) throws Exception {
		boolean[] passed = new boolean[1];
		call(request, passed);
		return passed[0];
	}

	@Test
	void requestsWithinTheLimitPass() throws Exception {
		for (int i = 0; i < LIMIT; i++) {
			assertTrue(passes(check("10.0.0.1")));
		}
	}

	@Test
	void requestOverTheLimitIs429WithRetryAfter() throws Exception {
		for (int i = 0; i < LIMIT; i++) {
			passes(check("10.0.0.1"));
		}
		clock.advance(Duration.ofSeconds(20));

		boolean[] passed = new boolean[1];
		MockHttpServletResponse response = call(check("10.0.0.1"), passed);

		assertFalse(passed[0]);
		assertEquals(429, response.getStatus());
		assertEquals("40", response.getHeader(HttpHeaders.RETRY_AFTER));
		assertTrue(response.getContentAsString().contains("\"code\":\"TOO_MANY_REQUESTS\""));
		assertFalse(response.getContentAsString().contains("Lyra"));
	}

	@Test
	void theWindowResets() throws Exception {
		for (int i = 0; i <= LIMIT; i++) {
			passes(check("10.0.0.1"));
		}
		clock.advance(WINDOW);
		assertTrue(passes(check("10.0.0.1")));
	}

	@Test
	void everyIpHasItsOwnCounter() throws Exception {
		for (int i = 0; i <= LIMIT; i++) {
			passes(check("10.0.0.1"));
		}
		assertTrue(passes(check("10.0.0.2")));
	}

	@Test
	void forwardedForHeaderDoesNotChangeTheCountedIp() throws Exception {
		// X-Forwarded-For lo scrive il client e nginx lo inoltra: non si usa mai
		for (int i = 0; i < LIMIT; i++) {
			MockHttpServletRequest request = check("203.0.113.9");
			request.addHeader("X-Forwarded-For", "198.51.100." + i);
			passes(request);
		}
		MockHttpServletRequest request = check("203.0.113.9");
		request.addHeader("X-Forwarded-For", "198.51.100.99");
		assertFalse(passes(request));
	}

	@Test
	void realIpWrittenByAnInternalProxyIsTheClient() throws Exception {
		for (int i = 0; i < LIMIT; i++) {
			MockHttpServletRequest request = check("172.18.0.5");
			request.addHeader("X-Real-IP", "198.51.100.1");
			assertTrue(passes(request));
		}
		MockHttpServletRequest same = check("172.18.0.5");
		same.addHeader("X-Real-IP", "198.51.100.1");
		assertFalse(passes(same));

		// Un altro client dietro lo stesso proxy ha il suo contatore
		MockHttpServletRequest other = check("172.18.0.5");
		other.addHeader("X-Real-IP", "198.51.100.2");
		assertTrue(passes(other));
	}

	@Test
	void realIpSentDirectlyByAnExternalClientIsIgnored() throws Exception {
		for (int i = 0; i < LIMIT; i++) {
			MockHttpServletRequest request = check("203.0.113.9");
			request.addHeader("X-Real-IP", "198.51.100." + i);
			passes(request);
		}
		MockHttpServletRequest request = check("203.0.113.9");
		request.addHeader("X-Real-IP", "198.51.100.99");
		assertFalse(passes(request));
	}

	@Test
	void otherMethodsOnTheSamePathAreNotLimited() throws Exception {
		for (int i = 0; i <= LIMIT; i++) {
			MockHttpServletRequest request = check("10.0.0.1");
			request.setMethod("POST");
			assertTrue(passes(request));
		}
	}

	@Test
	void everyFilterHasItsOwnCounters() throws Exception {
		IpRateLimitFilter reset = new IpRateLimitFilter("POST", IpRateLimitFilter.PASSWORD_RESET_PATH,
				LIMIT, WINDOW, clock);
		for (int i = 0; i <= LIMIT; i++) {
			passes(check("10.0.0.1"));
		}
		MockHttpServletRequest request = new MockHttpServletRequest("POST", IpRateLimitFilter.PASSWORD_RESET_PATH);
		request.setRequestURI(IpRateLimitFilter.PASSWORD_RESET_PATH);
		request.setRemoteAddr("10.0.0.1");
		MockFilterChain chain = new MockFilterChain();
		reset.doFilter(request, new MockHttpServletResponse(), chain);
		assertTrue(chain.getRequest() != null);
	}

	@Test
	void otherEndpointsAreNotLimited() throws Exception {
		for (int i = 0; i <= LIMIT; i++) {
			MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/players/me");
			request.setRequestURI("/api/players/me");
			request.setRemoteAddr("10.0.0.1");
			assertTrue(passes(request));
		}
	}
}
