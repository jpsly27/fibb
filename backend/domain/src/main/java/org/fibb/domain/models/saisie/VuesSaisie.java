package org.fibb.domain.models.saisie;

import org.fibb.domain.models.competitions.Competition;
import org.fibb.domain.models.competitions.JoueurEngage;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.stats.Anomalie;
import org.fibb.domain.models.vues.Vues;

import java.time.LocalDate;
import java.util.List;

/** Vues du back-office de saisie. */
public final class VuesSaisie {

    private VuesSaisie() {
    }

    /** Un match du tableau de bord, avec l'état de sa saisie et, s'il y a un brouillon, ses anomalies. */
    public record LigneSemaine(Match match, EtatSaisie etat, Brouillon brouillon, int erreurs, int alertes) {
    }

    /**
     * Tableau de bord d'une semaine (lundi → dimanche) ; {@code enRetard} : matchs joués avant cette semaine et
     * toujours sans résultat.
     */
    public record VueSemaine(LocalDate debut, LocalDate fin, List<LigneSemaine> matchs, List<LigneSemaine> enRetard,
                             Vues.Refs refs) {
    }

    public enum Source {
        /** Rien de saisi. */
        NOUVELLE,
        /** Brouillon en cours. */
        BROUILLON,
        /** Résultat publié, repris pour une correction. */
        PUBLIEE
    }

    public record FeuilleSaisie(Match match, Competition competition, List<JoueurEngage> effectifDomicile,
                                List<JoueurEngage> effectifExterieur, SaisieFeuille saisie, Source source,
                                Brouillon brouillon, List<Anomalie> anomalies, List<EntreeJournal> historique,
                                Vues.Refs refs) {
    }

    /** Résultat d'un contrôle, d'un enregistrement ou d'une publication. */
    public record ResultatSaisie(Match match, List<Anomalie> anomalies, boolean publiable, boolean publiee,
                                 Vues.Refs refs) {
    }
}
