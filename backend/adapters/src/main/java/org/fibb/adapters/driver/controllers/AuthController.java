package org.fibb.adapters.driver.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.fibb.adapters.responses.ConvertisseurAdmin;
import org.fibb.adapters.responses.ReponsesAdmin.CompteDto;
import org.fibb.adapters.responses.ReponsesAdmin.ConnexionRequete;
import org.fibb.adapters.securite.CompteConnecte;
import org.fibb.adapters.securite.NonConnecteException;
import org.fibb.adapters.securite.SessionsAdmin;
import org.fibb.domain.models.saisie.Compte;
import org.fibb.domain.ports.driver.ConnexionAdmin;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Connexion au back-office : session par cookie HttpOnly, jeton CSRF dans le cookie XSRF-TOKEN. */
@Tag(name = "Back-office : connexion")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final ConnexionAdmin connexion;
    private final SessionsAdmin sessions;

    public AuthController(ConnexionAdmin connexion, SessionsAdmin sessions) {
        this.connexion = connexion;
        this.sessions = sessions;
    }

    @GetMapping("/csrf")
    @Operation(summary = "Obtenir le jeton CSRF",
            description = "Dépose le cookie XSRF-TOKEN, à renvoyer dans l'en-tête X-XSRF-TOKEN de chaque écriture.")
    public Map<String, String> csrf(CsrfToken jeton) {
        jeton.getToken();
        return Map.of("entete", jeton.getHeaderName());
    }

    @PostMapping("/connexion")
    @Operation(summary = "Se connecter", description = "Ouvre la session du back-office (10 tentatives / 5 min).")
    public CompteDto connecter(@RequestBody ConnexionRequete requete, HttpServletRequest http,
                               HttpServletResponse reponse) {
        Compte compte = connexion.connecter(requete.email(), requete.motDePasse());
        sessions.ouvrir(http, reponse, compte);
        return ConvertisseurAdmin.compte(compte);
    }

    @PostMapping("/deconnexion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Se déconnecter")
    public void deconnecter(HttpServletRequest http, HttpServletResponse reponse) {
        sessions.fermer(http, reponse);
    }

    @GetMapping("/moi")
    @Operation(summary = "Compte connecté", description = "401 si la session est absente ou le compte désactivé.")
    public CompteDto moi() {
        CompteConnecte c = SessionsAdmin.compteConnecte();
        if (c == null) {
            throw new NonConnecteException();
        }
        return connexion.compteActif(c.id()).map(ConvertisseurAdmin::compte).orElseThrow(NonConnecteException::new);
    }
}
