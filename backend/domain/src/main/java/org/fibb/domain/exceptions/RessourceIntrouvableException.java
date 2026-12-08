package org.fibb.domain.exceptions;

import java.util.Map;

public class RessourceIntrouvableException extends DomaineException {

    public RessourceIntrouvableException(String ressource, Object id) {
        super("INTROUVABLE", ressource + " introuvable.", Map.of("ressource", ressource, "id", String.valueOf(id)));
    }
}
