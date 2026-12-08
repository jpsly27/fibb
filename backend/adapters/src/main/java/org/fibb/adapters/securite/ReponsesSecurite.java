package org.fibb.adapters.securite;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.fibb.adapters.responses.ErreurApi;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Réponses 401 et 403 de Spring Security au même format que les autres erreurs de l'API. */
@Component
public class ReponsesSecurite implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper json;

    public ReponsesSecurite(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public void commence(HttpServletRequest requete, HttpServletResponse reponse, AuthenticationException exception)
            throws IOException {
        ecrire(reponse, HttpServletResponse.SC_UNAUTHORIZED, ErreurApi.de("NON_CONNECTE", "Connectez-vous pour continuer."));
    }

    @Override
    public void handle(HttpServletRequest requete, HttpServletResponse reponse, AccessDeniedException exception)
            throws IOException {
        ErreurApi erreur = exception instanceof CsrfException
                ? ErreurApi.de("JETON_CSRF_INVALIDE", "Votre session a expiré. Rechargez la page puis recommencez.")
                : ErreurApi.de("ACCES_REFUSE", "Vous n'avez pas accès à cette page.");
        ecrire(reponse, HttpServletResponse.SC_FORBIDDEN, erreur);
    }

    private void ecrire(HttpServletResponse reponse, int statut, ErreurApi erreur) throws IOException {
        reponse.setStatus(statut);
        reponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
        reponse.setCharacterEncoding(StandardCharsets.UTF_8.name());
        reponse.setHeader("Cache-Control", "no-store");
        reponse.getWriter().write(json.writeValueAsString(erreur));
    }
}
