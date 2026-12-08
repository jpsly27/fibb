package org.fibb.domain.exceptions;

import java.util.Map;

public class DonneesInvalidesException extends DomaineException {

    public DonneesInvalidesException(String code, String message) {
        super(code, message, Map.of());
    }

    public DonneesInvalidesException(String code, String message, Map<String, Object> details) {
        super(code, message, details);
    }
}
