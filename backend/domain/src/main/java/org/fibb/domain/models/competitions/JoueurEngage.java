package org.fibb.domain.models.competitions;

/** Joueur inscrit dans l'effectif d'une équipe pour une compétition, avec son numéro de maillot. */
public record JoueurEngage(String competitionId, Long equipeId, Long joueurId, Integer numero) {
}
