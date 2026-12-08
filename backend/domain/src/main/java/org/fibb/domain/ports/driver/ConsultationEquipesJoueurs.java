package org.fibb.domain.ports.driver;

import org.fibb.domain.models.vues.Vues;

public interface ConsultationEquipesJoueurs {

    /** @param competitionId compétition affichée ; nulle = la plus récente de l'équipe. */
    Vues.FicheEquipe equipe(String slugOuId, String competitionId);

    Vues.FicheJoueur joueur(String slugOuId);

    Vues.Recherche rechercher(String texte);
}
