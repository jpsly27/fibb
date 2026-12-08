package org.fibb.adapters.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * @param dossierMedias dossier des images servies sous /media (data/web, sortie de scripts/optimize-media.mjs)
 * @param dossierDonnees dossier des données récupérées (data : competitions.json, content.json)
 * @param importAuDemarrage importe les données du site et la saison de démonstration si la base est vide
 * @param urlPublique adresse du site (liens, CORS par défaut)
 * @param originesAutorisees adresses des sites qui relaient l'API (en-tête Origin admis pour les écritures du
 *                           back-office) ; par défaut l'adresse publique seule
 */
@ConfigurationProperties(prefix = "app")
public record ProprietesApplication(String dossierMedias, String dossierDonnees, boolean importAuDemarrage,
                                    String urlPublique, List<String> originesAutorisees) {
}
