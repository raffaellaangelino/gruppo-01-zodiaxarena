package com.l9_anagrams.exception;

/** Diventa un 404 RESOURCE_NOT_FOUND, anche per le risorse che esistono ma sono di un altro giocatore. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
