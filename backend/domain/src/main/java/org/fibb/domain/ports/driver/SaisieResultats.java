package org.fibb.domain.ports.driver;

import org.fibb.domain.models.saisie.Acteur;
import org.fibb.domain.models.saisie.EntreeJournal;
import org.fibb.domain.models.saisie.SaisieFeuille;
import org.fibb.domain.models.saisie.VuesSaisie;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Saisie hebdomadaire des résultats : tableau de bord de la semaine, feuille de match, contrôles, brouillon,
 * publication (classements et statistiques se recalculent d'eux-mêmes), calendrier et journal.
 */
public interface SaisieResultats {

    /** Semaine (lundi → dimanche) qui contient {@code jour}. */
    VuesSaisie.VueSemaine semaine(LocalDate jour);

    VuesSaisie.FeuilleSaisie feuille(Long matchId);

    /** Contrôle sans rien enregistrer. */
    VuesSaisie.ResultatSaisie controler(Long matchId, SaisieFeuille saisie);

    VuesSaisie.ResultatSaisie enregistrerBrouillon(Long matchId, SaisieFeuille saisie, Acteur acteur);

    void abandonnerBrouillon(Long matchId, Acteur acteur);

    /** Refusée tant qu'il reste une erreur ; corriger une feuille déjà publiée est réservé à l'administrateur. */
    VuesSaisie.ResultatSaisie publier(Long matchId, SaisieFeuille saisie, Acteur acteur);

    void reporter(Long matchId, Acteur acteur);

    void programmer(Long matchId, LocalDateTime dateHeure, String salle, Acteur acteur);

    List<EntreeJournal> journal(int limite);
}
