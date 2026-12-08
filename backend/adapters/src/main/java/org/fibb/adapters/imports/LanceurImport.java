package org.fibb.adapters.imports;

import lombok.extern.slf4j.Slf4j;
import org.fibb.adapters.config.ProprietesApplication;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Au démarrage, sur une base vide : import des championnats du site actuel et génération de la saison de
 * démonstration ; puis, dès que data/content.json existe, import des contenus éditoriaux.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.import-au-demarrage", havingValue = "true")
public class LanceurImport implements ApplicationRunner {

    private final ProprietesApplication proprietes;
    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;
    private final ObjectMapper json;
    private final Ecriture ecriture;
    private final ImportSite site;
    private final SaisonDemo demo;
    private final ImportContenus contenus;
    private final Clock horloge;

    public LanceurImport(ProprietesApplication proprietes, JdbcClient jdbc, TransactionTemplate transaction,
                         ObjectMapper json, Ecriture ecriture, ImportSite site, SaisonDemo demo, ImportContenus contenus,
                         Clock horloge) {
        this.proprietes = proprietes;
        this.jdbc = jdbc;
        this.transaction = transaction;
        this.json = json;
        this.ecriture = ecriture;
        this.site = site;
        this.demo = demo;
        this.contenus = contenus;
        this.horloge = horloge;
    }

    @Override
    public void run(ApplicationArguments args) {
        Path donnees = Path.of(proprietes.dossierDonnees()).toAbsolutePath().normalize();
        Medias medias = new Medias(Path.of(proprietes.dossierMedias()).toAbsolutePath().normalize(), json);
        if (compter("saison") == 0) {
            long debut = System.currentTimeMillis();
            transaction.executeWithoutResult(s -> {
                ecriture.chargerSlugsExistants();
                Path competitions = donnees.resolve("competitions.json");
                if (Files.exists(competitions)) {
                    site.importer(competitions, medias);
                } else {
                    log.warn("{} absent : pas d'historique importé (lancer scripts/scrape-competitions.mjs)", competitions);
                }
                demo.generer(LocalDate.now(horloge));
            });
            log.info("Championnats importés en {} ms", System.currentTimeMillis() - debut);
        }
        Path contenu = donnees.resolve("content.json");
        if (compter("actualite") == 0 && Files.exists(contenu)) {
            transaction.executeWithoutResult(s -> contenus.importer(contenu, medias, joueursParCle()));
        }
    }

    private long compter(String table) {
        return jdbc.sql("select count(*) from " + table).query(Long.class).single();
    }

    private Map<String, Long> joueursParCle() {
        Map<String, Long> m = new HashMap<>();
        jdbc.sql("select id, nom_complet, genre from joueur where not demo")
                .query(rs -> {
                    m.put(Noms.cle(rs.getString("nom_complet")) + "|" + rs.getString("genre"), rs.getLong("id"));
                });
        return m;
    }
}
