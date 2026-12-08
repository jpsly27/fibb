package org.fibb.domain.exceptions;

import java.util.Map;

/** Action réservée à un autre rôle (ex. corriger une feuille déjà publiée). */
public class AccesRefuseException extends DomaineException {

    public AccesRefuseException(String message) {
        super("ACCES_REFUSE", message, Map.of());
    }
}
