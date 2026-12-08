package org.fibb.adapters.securite;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite les tentatives de connexion au back-office : {@value #LIMITE} par {@value #MINUTES} minutes et par adresse,
 * puis 429 avec Retry-After. Deux compteurs : l'adresse annoncée par le relais Next.js (dernier élément de
 * X-Forwarded-For) et l'adresse réellement connectée, {@value #FACTEUR_RELAIS} fois plus large (elle est commune à
 * tous les visiteurs qui passent par le relais, mais ne se falsifie pas). Compteurs en mémoire : une seule instance de
 * l'API suffit pour la fédération.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LimiteConnexions extends OncePerRequestFilter {

    static final String CHEMIN = "/api/v1/auth/connexion";
    static final int LIMITE = 10;
    static final int MINUTES = 5;
    static final int FACTEUR_RELAIS = 5;
    private static final int CLES_MAX = 50_000;

    private record Fenetre(Instant fin, int demandes) {
    }

    private final Map<String, Fenetre> fenetres = new ConcurrentHashMap<>();
    private final Clock horloge;
    private final boolean actives;

    public LimiteConnexions(Clock horloge, @Value("${app.limites.actives:true}") boolean actives) {
        this.horloge = horloge;
        this.actives = actives;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest requete) {
        return !actives || !"POST".equals(requete.getMethod())
                || !CHEMIN.equals(requete.getRequestURI().substring(requete.getContextPath().length()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain suite)
            throws ServletException, IOException {
        String connectee = requete.getRemoteAddr();
        String annoncee = annoncee(requete);
        Duration periode = Duration.ofMinutes(MINUTES);
        long attente = consommer("client|" + annoncee, LIMITE, periode);
        if (attente == 0 && !annoncee.equals(connectee)) {
            attente = consommer("relais|" + connectee, LIMITE * FACTEUR_RELAIS, periode);
        }
        if (attente > 0) {
            long minutes = Math.max(1, (attente + 59) / 60);
            reponse.setStatus(429);
            reponse.setHeader("Retry-After", Long.toString(attente));
            reponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
            reponse.setCharacterEncoding("UTF-8");
            reponse.getWriter().write("{\"code\":\"TROP_DE_TENTATIVES\",\"message\":\"Trop de tentatives de connexion. "
                    + "Réessayez dans " + minutes + (minutes > 1 ? " minutes" : " minute") + ".\",\"details\":{}}");
            return;
        }
        suite.doFilter(requete, reponse);
    }

    private static String annoncee(HttpServletRequest requete) {
        String transmise = requete.getHeader("X-Forwarded-For");
        if (transmise == null || transmise.isBlank()) {
            return requete.getRemoteAddr();
        }
        String[] parties = transmise.split(",");
        String derniere = parties[parties.length - 1].strip();
        return derniere.isEmpty() ? requete.getRemoteAddr() : derniere;
    }

    /** Secondes à attendre si la limite est atteinte (la demande n'est alors pas comptée), 0 sinon. */
    long consommer(String cle, int limite, Duration periode) {
        Instant maintenant = horloge.instant();
        if (fenetres.size() > CLES_MAX) {
            fenetres.values().removeIf(f -> !f.fin().isAfter(maintenant));
        }
        long[] attente = {0};
        fenetres.compute(cle, (k, f) -> {
            if (f == null || !f.fin().isAfter(maintenant)) {
                return new Fenetre(maintenant.plus(periode), 1);
            }
            if (f.demandes() >= limite) {
                attente[0] = Math.max(1, Duration.between(maintenant, f.fin()).toSeconds());
                return f;
            }
            return new Fenetre(f.fin(), f.demandes() + 1);
        });
        return attente[0];
    }

    /** Tests : remet les compteurs à zéro. */
    public void vider() {
        fenetres.clear();
    }
}
