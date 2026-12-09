package com.l9_anagrams.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReservedNicknamesTest {

	@Test
	void pathSegmentsAreReservedIgnoringCase() {
		assertTrue(ReservedNicknames.isReserved("search"));
		assertTrue(ReservedNicknames.isReserved("Search"));
		assertTrue(ReservedNicknames.isReserved(" ME "));
		assertFalse(ReservedNicknames.isReserved("searcher"));
		assertFalse(ReservedNicknames.isReserved(null));
	}
}
