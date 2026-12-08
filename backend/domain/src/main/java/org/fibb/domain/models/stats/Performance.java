package org.fibb.domain.models.stats;

import java.time.LocalDateTime;

/**
 * Une performance sur un match (record de saison, meilleur match d'un joueur…).
 * {@code joueurId} est nul pour une performance collective.
 */
public record Performance(CategorieStat categorie, double valeur, Long matchId, Long joueurId, Long equipeId,
                          Long adversaireId, LocalDateTime date) {
}
