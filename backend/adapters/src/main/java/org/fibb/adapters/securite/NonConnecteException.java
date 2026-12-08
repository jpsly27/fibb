package org.fibb.adapters.securite;

/** Session absente, expirée, ou compte désactivé depuis la connexion : 401. */
public class NonConnecteException extends RuntimeException {

    public NonConnecteException() {
        super("Connectez-vous pour continuer.");
    }
}
