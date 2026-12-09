package com.l9_anagrams.exception;

import java.util.List;

/**
 * Diventa un 422: una regola del gioco impedisce l'operazione.
 *
 * <p>
 * Le regole violate vanno in {@code fieldErrors.rules} della risposta, come codici
 * (es. {@code FACTION_MISSING}) o messaggi.
 */
public class RuleViolationException extends RuntimeException{
    private final ApiErrorCode code;
    private final List<String> violations;

    public RuleViolationException(List<String> violations) {
        this(ApiErrorCode.RULE_VIOLATION, violations);
    }

    /** Con un codice specifico per il frontend (es. {@code CARD_NOT_OWNED}, {@code DECK_INVALID}). */
    public RuleViolationException(ApiErrorCode code, List<String> violations) {
        super(String.join("; ", violations));
        this.code = code;
        this.violations = violations;
    }

    public ApiErrorCode getCode() {
        return code;
    }

    public List<String> getViolations() {
        return violations;
    }

}
