package org.fibb.adapters.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.filter.ShallowEtagHeaderFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * Images sous /media : les noms contiennent l'empreinte du contenu (scripts/optimize-media.mjs), on peut donc les
 * mettre en cache un an sans risque d'image périmée. Réponses de l'API : ETag, pour qu'un navigateur ou le
 * frontend ne retélécharge rien tant que les données n'ont pas changé (mise à jour hebdomadaire). Back-office et
 * connexion : jamais en cache (no-store, ce qui désactive aussi l'ETag).
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ProprietesApplication proprietes;

    public WebConfig(ProprietesApplication proprietes) {
        this.proprietes = proprietes;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String dossier = Path.of(proprietes.dossierMedias()).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/media/**")
                .addResourceLocations(dossier.endsWith("/") ? dossier : dossier + "/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest requete, HttpServletResponse reponse, Object handler) {
                reponse.setHeader("Cache-Control", "no-store");
                return true;
            }
        }).addPathPatterns("/api/v1/admin/**", "/api/v1/auth/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // Le navigateur appelle l'API par le relais de Next (même origine pour lui), mais Spring reçoit l'en-tête Origin
        // du site : les écritures du back-office ne sont admises que depuis les adresses du site. Première règle qui
        // correspond = règle appliquée, donc les plus précises d'abord.
        String[] origines = proprietes.originesAutorisees().toArray(String[]::new);
        for (String chemin : List.of("/api/v1/auth/**", "/api/v1/admin/**")) {
            registry.addMapping(chemin).allowedOrigins(origines).allowedMethods("GET", "POST", "PUT", "DELETE");
        }
        registry.addMapping("/api/**").allowedOrigins(origines).allowedMethods("GET");
    }

    @Bean
    FilterRegistrationBean<ShallowEtagHeaderFilter> etags() {
        FilterRegistrationBean<ShallowEtagHeaderFilter> filtre = new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
        filtre.addUrlPatterns("/api/v1/*");
        return filtre;
    }
}
