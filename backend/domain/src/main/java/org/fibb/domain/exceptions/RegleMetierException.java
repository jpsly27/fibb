package org.fibb.domain.exceptions;

import java.util.Map;

public class RegleMetierException extends DomaineException {

    public RegleMetierException(String code, String message, Map<String, Object> details) {
        super(code, message, details);
    }
}
