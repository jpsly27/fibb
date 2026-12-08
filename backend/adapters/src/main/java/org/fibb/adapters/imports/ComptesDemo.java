package org.fibb.adapters.imports;

import lombok.extern.slf4j.Slf4j;
import org.fibb.domain.models.saisie.Role;
import org.fibb.domain.ports.driven.CompteRepo;
import org.fibb.domain.ports.driven.HacheurMotDePasse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Comptes de démonstration du back-office (un administrateur, un statisticien), créés au démarrage si aucun compte
 * n'existe. Adresses et mots de passe : {@code app.comptes-demo.*} dans {@code comptes-demo.properties} (fichier local
 * ignoré par git, modèle {@code .example} à côté ; surchargeables par variables d'environnement). À désactiver hors
 * démo : {@code COMPTES_DEMO=false}.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.comptes-demo.actifs", havingValue = "true")
public class ComptesDemo implements ApplicationRunner {

    private final CompteRepo comptes;
    private final HacheurMotDePasse hacheur;
    private final String emailAdmin;
    private final String motDePasseAdmin;
    private final String emailStatisticien;
    private final String motDePasseStatisticien;

    public ComptesDemo(CompteRepo comptes, HacheurMotDePasse hacheur,
                       @Value("${app.comptes-demo.admin.email}") String emailAdmin,
                       @Value("${app.comptes-demo.admin.mot-de-passe}") String motDePasseAdmin,
                       @Value("${app.comptes-demo.statisticien.email}") String emailStatisticien,
                       @Value("${app.comptes-demo.statisticien.mot-de-passe}") String motDePasseStatisticien) {
        this.comptes = comptes;
        this.hacheur = hacheur;
        this.emailAdmin = emailAdmin;
        this.motDePasseAdmin = motDePasseAdmin;
        this.emailStatisticien = emailStatisticien;
        this.motDePasseStatisticien = motDePasseStatisticien;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (comptes.nombre() > 0) {
            return;
        }
        comptes.creer(emailAdmin, "Secrétariat FIBB (démo)", Role.ADMINISTRATEUR, hacheur.hacher(motDePasseAdmin));
        comptes.creer(emailStatisticien, "Statisticien (démo)", Role.STATISTICIEN, hacheur.hacher(motDePasseStatisticien));
        log.info("Comptes de démonstration du back-office créés : {} et {}", emailAdmin, emailStatisticien);
    }
}
