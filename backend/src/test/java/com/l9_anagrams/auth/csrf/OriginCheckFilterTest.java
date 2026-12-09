package com.l9_anagrams.auth.csrf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.l9_anagrams.auth.jwt.AuthCookies;

import jakarta.servlet.http.Cookie;

class OriginCheckFilterTest {
	private static final String FRONTEND = "http://localhost:8080";
	private static final String EVIL = "http://evil.example";

	private final OriginCheckFilter filter = new OriginCheckFilter(List.of(FRONTEND + "/", "http://localhost:5173"));

	private static MockHttpServletRequest request(String method, String uri) {
		MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
		request.setRequestURI(uri);
		return request;
	}

	private static MockHttpServletRequest withAccessCookie(MockHttpServletRequest request) {
		request.setCookies(new Cookie(AuthCookies.ACCESS_COOKIE, "jwt"));
		return request;
	}

	/** Esegue il filtro: true se la richiesta è passata alla catena. */
	private boolean passes(MockHttpServletRequest request, MockHttpServletResponse response) throws Exception {
		MockFilterChain chain = new MockFilterChain();
		filter.doFilter(request, response, chain);
		return chain.getRequest() != null;
	}

	private boolean passes(MockHttpServletRequest request) throws Exception {
		return passes(request, new MockHttpServletResponse());
	}

	@Test
	void cookieRequestFromTheFrontendOriginPasses() throws Exception {
		MockHttpServletRequest request = withAccessCookie(request("POST", "/api/challenges"));
		request.addHeader(HttpHeaders.ORIGIN, FRONTEND);
		assertTrue(passes(request));
	}

	@Test
	void originComparisonIgnoresCaseAndTrailingSlash() throws Exception {
		MockHttpServletRequest request = withAccessCookie(request("PUT", "/api/decks/1"));
		request.addHeader(HttpHeaders.ORIGIN, "HTTP://LOCALHOST:5173/");
		assertTrue(passes(request));
	}

	@Test
	void cookieRequestFromAnotherOriginIsRejectedWith403() throws Exception {
		MockHttpServletRequest request = withAccessCookie(request("DELETE", "/api/friends/3"));
		request.addHeader(HttpHeaders.ORIGIN, EVIL);
		MockHttpServletResponse response = new MockHttpServletResponse();

		assertEquals(false, passes(request, response));
		assertEquals(403, response.getStatus());
		assertTrue(response.getContentAsString().contains("\"code\":\"CSRF_ORIGIN_REJECTED\""));
	}

	@Test
	void anotherPortOfTheSameHostIsAnotherOrigin() throws Exception {
		MockHttpServletRequest request = withAccessCookie(request("POST", "/api/trades"));
		request.addHeader(HttpHeaders.ORIGIN, "http://localhost:9999");
		assertEquals(false, passes(request));
	}

	@Test
	void opaqueNullOriginIsRejected() throws Exception {
		MockHttpServletRequest request = withAccessCookie(request("POST", "/api/trades"));
		request.addHeader(HttpHeaders.ORIGIN, "null");
		assertEquals(false, passes(request));
	}

	@Test
	void cookieRequestWithoutOriginAndRefererIsRejected() throws Exception {
		assertEquals(false, passes(withAccessCookie(request("POST", "/api/challenges"))));
	}

	@Test
	void refererOfAnAllowedOriginReplacesAMissingOrigin() throws Exception {
		MockHttpServletRequest request = withAccessCookie(request("POST", "/api/challenges"));
		request.addHeader(HttpHeaders.REFERER, FRONTEND + "/sfide?tab=ricevute");
		assertTrue(passes(request));
	}

	@Test
	void refererOfAnotherOriginIsRejected() throws Exception {
		MockHttpServletRequest request = withAccessCookie(request("POST", "/api/challenges"));
		request.addHeader(HttpHeaders.REFERER, EVIL + "/page");
		assertEquals(false, passes(request));
	}

	@Test
	void refreshCookieIsProtectedToo() throws Exception {
		MockHttpServletRequest request = request("POST", "/api/auth/refresh");
		request.setCookies(new Cookie(AuthCookies.REFRESH_COOKIE, "refresh"));
		request.addHeader(HttpHeaders.ORIGIN, EVIL);
		assertEquals(false, passes(request));
	}

	@Test
	void bearerRequestsAreNotChecked() throws Exception {
		MockHttpServletRequest request = withAccessCookie(request("POST", "/api/challenges"));
		request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer jwt");
		request.addHeader(HttpHeaders.ORIGIN, EVIL);
		assertTrue(passes(request));
	}

	@Test
	void requestWithoutCookiesAndOriginPasses() throws Exception {
		// curl e client non browser: nessun cookie di sessione da sfruttare
		assertTrue(passes(request("POST", "/api/auth/login")));
	}

	@Test
	void loginFromAnotherOriginIsRejected() throws Exception {
		MockHttpServletRequest request = request("POST", "/api/auth/login");
		request.addHeader(HttpHeaders.ORIGIN, EVIL);
		assertEquals(false, passes(request));
	}

	@Test
	void safeMethodsAreNotChecked() throws Exception {
		MockHttpServletRequest request = withAccessCookie(request("GET", "/api/players/me"));
		request.addHeader(HttpHeaders.ORIGIN, EVIL);
		MockFilterChain chain = new MockFilterChain();
		filter.doFilter(request, new MockHttpServletResponse(), chain);
		assertNotNull(chain.getRequest());
	}

	@Test
	void pathsOutsideTheApiAreNotChecked() throws Exception {
		MockHttpServletRequest request = withAccessCookie(request("POST", "/actuator/health"));
		request.addHeader(HttpHeaders.ORIGIN, EVIL);
		MockFilterChain chain = new MockFilterChain();
		filter.doFilter(request, new MockHttpServletResponse(), chain);
		assertNotNull(chain.getRequest());
	}
}
