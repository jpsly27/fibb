package org.fibb.adapters.config.security;

import org.fibb.adapters.securite.ReponsesSecurite;
import org.fibb.adapters.securite.SessionsAdmin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

/**
 * Site public en accès libre ; back-office (/api/v1/admin) réservé aux comptes connectés. Session par cookie HttpOnly
 * et protection CSRF « SPA » comme etudiants-ci : le frontend lit le cookie XSRF-TOKEN et le renvoie dans l'en-tête
 * X-XSRF-TOKEN. La connexion est vérifiée par le domaine (ConnexionAdmin), pas par un formulaire Spring.
 * <p>
 * Pas d'en-têtes anti-cache globaux : l'API publique garde ses ETag et le cache d'une minute du frontend ; les
 * réponses du back-office sont marquées « no-store » par WebConfig.
 */
@Configuration
@EnableWebSecurity
public class SecuriteConfig {

    @Bean
    SecurityFilterChain filtreSecurite(HttpSecurity http, ReponsesSecurite reponses,
                                       SecurityContextRepository depotContexte) throws Exception {
        http
                .csrf(csrf -> csrf.spa())
                .securityContext(contexte -> contexte.securityContextRepository(depotContexte))
                .authorizeHttpRequests(acces -> acces
                        .requestMatchers("/api/v1/admin/**").hasAuthority(SessionsAdmin.BACK_OFFICE)
                        .anyRequest().permitAll())
                .headers(entetes -> entetes.cacheControl(cache -> cache.disable()))
                .exceptionHandling(erreurs -> erreurs.authenticationEntryPoint(reponses).accessDeniedHandler(reponses))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable);
        return http.build();
    }

    @Bean
    SecurityContextRepository depotContexteSecurite() {
        return new HttpSessionSecurityContextRepository();
    }

    /** Aucun compte en mémoire : évite le mot de passe généré par Spring Boot. */
    @Bean
    UserDetailsService aucunUtilisateurEnMemoire() {
        return identifiant -> {
            throw new UsernameNotFoundException("Authentification gérée par le domaine");
        };
    }
}
