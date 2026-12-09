package com.l9_anagrams.dto;

import java.util.List;

/** @param violations problemi nel formato {@code "V8: ELEMENT_MISSING EARTH"}; vuota se il mazzo è valido */
public record DeckValidationDto(boolean valid, List<String> violations) {

}
