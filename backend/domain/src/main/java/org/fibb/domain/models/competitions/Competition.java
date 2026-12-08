package org.fibb.domain.models.competitions;

import org.fibb.domain.models.referentiel.Division;
import org.fibb.domain.models.referentiel.Genre;

/**
 * Un championnat d'une saison : division × genre (ex. « n1-hommes-2026-2027 »).
 * {@code qualifiesPlayoffs} : nombre d'équipes qualifiées pour la phase finale (0 = pas de playoffs).
 * {@code note} : précision sur les données d'une compétition de démonstration (null si rien à signaler).
 */
public record Competition(String id, String saisonId, Division division, Genre genre, String nom,
                          Integer journeesPrevues, int qualifiesPlayoffs, boolean demo, String note) {
}
