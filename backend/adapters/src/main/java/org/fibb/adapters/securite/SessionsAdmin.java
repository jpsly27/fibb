package org.fibb.adapters.securite;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.fibb.domain.models.saisie.Compte;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Ouvre et ferme la session du back-office après une connexion vérifiée par le domaine (cookie HttpOnly, nouvel
 * identifiant de session à la connexion contre la fixation de session, nouveau jeton CSRF).
 */
@Component
public class SessionsAdmin {

    /** Autorité commune à tous les comptes : l'accès à /api/v1/admin. Le rôle fin est vérifié par le domaine. */
    public static final String BACK_OFFICE = "BACK_OFFICE";

    private final SecurityContextRepository depotContexte;
    private final CookieCsrfTokenRepository depotCsrf = CookieCsrfTokenRepository.withHttpOnlyFalse();

    public SessionsAdmin(SecurityContextRepository depotContexte) {
        this.depotContexte = depotContexte;
    }

    public void ouvrir(HttpServletRequest requete, HttpServletResponse reponse, Compte compte) {
        if (requete.getSession(false) != null) {
            requete.changeSessionId();
        } else {
            requete.getSession(true);
        }
        var authentification = UsernamePasswordAuthenticationToken.authenticated(
                new CompteConnecte(compte.id(), compte.nom()), null, List.of(new SimpleGrantedAuthority(BACK_OFFICE)));
        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(authentification);
        SecurityContextHolder.setContext(contexte);
        depotContexte.saveContext(contexte, requete, reponse);
        // Nouveau jeton CSRF après connexion : le frontend le redemande (GET /auth/csrf)
        depotCsrf.saveToken(null, requete, reponse);
    }

    public void fermer(HttpServletRequest requete, HttpServletResponse reponse) {
        HttpSession session = requete.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        depotCsrf.saveToken(null, requete, reponse);
    }

    public static CompteConnecte compteConnecte() {
        var authentification = SecurityContextHolder.getContext().getAuthentication();
        return authentification != null && authentification.getPrincipal() instanceof CompteConnecte c ? c : null;
    }
}
