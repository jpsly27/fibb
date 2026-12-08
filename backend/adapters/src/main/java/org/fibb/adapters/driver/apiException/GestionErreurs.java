package org.fibb.adapters.driver.apiException;

import lombok.extern.slf4j.Slf4j;
import org.fibb.adapters.responses.ErreurApi;
import org.fibb.adapters.securite.NonConnecteException;
import org.fibb.adapters.securite.ServiceSatureException;
import org.fibb.domain.exceptions.AccesRefuseException;
import org.fibb.domain.exceptions.DomaineException;
import org.fibb.domain.exceptions.IdentifiantsInvalidesException;
import org.fibb.domain.exceptions.RegleMetierException;
import org.fibb.domain.exceptions.RessourceIntrouvableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;
import java.util.UUID;

/**
 * Traduit les exceptions en réponses {code, message, details} avec le bon statut HTTP.
 */
@Slf4j
@RestControllerAdvice
public class GestionErreurs {

    @ExceptionHandler(DomaineException.class)
    ResponseEntity<ErreurApi> domaine(DomaineException e) {
        HttpStatus statut = e instanceof RessourceIntrouvableException ? HttpStatus.NOT_FOUND
                : e instanceof RegleMetierException ? HttpStatus.UNPROCESSABLE_CONTENT
                : e instanceof IdentifiantsInvalidesException ? HttpStatus.UNAUTHORIZED
                : e instanceof AccesRefuseException ? HttpStatus.FORBIDDEN
                : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(statut).body(new ErreurApi(e.getCode(), e.getMessage(), e.getDetails()));
    }

    @ExceptionHandler(NonConnecteException.class)
    ResponseEntity<ErreurApi> nonConnecte(NonConnecteException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ErreurApi.de("NON_CONNECTE", e.getMessage()));
    }

    @ExceptionHandler(ServiceSatureException.class)
    ResponseEntity<ErreurApi> sature(ServiceSatureException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).header("Retry-After", "5")
                .body(ErreurApi.de("SERVICE_SATURE", e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErreurApi> parametreInvalide(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(new ErreurApi("REQUETE_INVALIDE",
                "Valeur invalide pour le paramètre « " + e.getName() + " ».",
                Map.of("parametre", e.getName(), "valeur", String.valueOf(e.getValue()))));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            HandlerMethodValidationException.class})
    ResponseEntity<ErreurApi> requeteIllisible(Exception e) {
        return ResponseEntity.badRequest()
                .body(ErreurApi.de("REQUETE_INVALIDE", "La requête est mal formée : vérifiez les paramètres."));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErreurApi> methode() {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ErreurApi.de("METHODE_NON_AUTORISEE", "Méthode non autorisée sur cette adresse."));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErreurApi> introuvable() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErreurApi.de("INTROUVABLE", "Adresse inconnue."));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErreurApi> inattendue(Exception e) {
        String reference = UUID.randomUUID().toString().substring(0, 8);
        log.error("Erreur inattendue (référence {})", reference, e);
        return ResponseEntity.internalServerError().body(new ErreurApi("ERREUR_INTERNE",
                "Une erreur est survenue. Réessayez dans un instant.", Map.of("reference", reference)));
    }
}
