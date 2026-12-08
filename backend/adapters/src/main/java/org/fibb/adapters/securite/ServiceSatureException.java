package org.fibb.adapters.securite;

/** Trop de calculs de mots de passe en même temps : 503, le client réessaie un peu plus tard. */
public class ServiceSatureException extends RuntimeException {

    public ServiceSatureException(String message) {
        super(message);
    }
}
