package org.fibb.domain.exceptions;

import java.util.Map;

/** Connexion refusée. Le message ne dit pas si l'adresse existe. */
public class IdentifiantsInvalidesException extends DomaineException {

    public IdentifiantsInvalidesException() {
        super("IDENTIFIANTS_INVALIDES", "Adresse e-mail ou mot de passe incorrect.", Map.of());
    }
}
