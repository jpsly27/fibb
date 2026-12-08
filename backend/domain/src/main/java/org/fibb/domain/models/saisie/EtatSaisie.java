package org.fibb.domain.models.saisie;

import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.StatutMatch;

import java.time.LocalDateTime;

/** Où en est la saisie d'un match, vu du tableau de bord de la semaine. */
public enum EtatSaisie {
    /** Pas encore joué. */
    A_VENIR,
    /** Joué, rien de saisi : le site affiche « résultat en attente ». */
    A_SAISIR,
    /** Feuille commencée, pas encore visible sur le site. */
    BROUILLON,
    /** Résultat publié : classements et statistiques à jour. */
    PUBLIE,
    /** Reporté à une date à fixer. */
    REPORTE;

    public static EtatSaisie de(Match m, boolean brouillon, LocalDateTime maintenant) {
        if (m.statut().joue()) {
            return PUBLIE;
        }
        if (m.statut() == StatutMatch.REPORTE) {
            return REPORTE;
        }
        if (brouillon) {
            return BROUILLON;
        }
        return m.dateHeure() != null && m.dateHeure().isBefore(maintenant) ? A_SAISIR : A_VENIR;
    }
}
