package org.fibb.domain.exceptions;

import java.util.Map;

/**
 * Erreur métier : un code stable (lu par le frontend), un message en français prêt à afficher
 * et des détails facultatifs. Les adaptateurs la traduisent en {code, message, details}.
 */
public abstract class DomaineException extends RuntimeException {

    private final String code;
    private final transient Map<String, Object> details;

    protected DomaineException(String code, String message, Map<String, Object> details) {
        super(message);
        this.code = code;
        this.details = details == null ? Map.of() : Map.copyOf(details);
    }

    public String getCode() {
        return code;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}
