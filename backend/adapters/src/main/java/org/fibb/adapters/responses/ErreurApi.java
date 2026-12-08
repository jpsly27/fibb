package org.fibb.adapters.responses;

import java.util.Map;

/** Corps de toute réponse d'erreur : un code stable lu par le frontend, un message prêt à afficher. */
public record ErreurApi(String code, String message, Map<String, Object> details) {

    public static ErreurApi de(String code, String message) {
        return new ErreurApi(code, message, Map.of());
    }
}
