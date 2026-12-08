package org.fibb.domain.models.referentiel;

/**
 * Équipe d'un club dans un genre et une catégorie (ex. « ABC Hommes », « ABC Espoirs Dames »).
 * {@code nomCourt} est le sigle affiché dans les tableaux, {@code nomClub} le nom complet du club.
 */
public record Equipe(Long id, Long clubId, String nom, String nomCourt, String nomClub, String ville, Genre genre,
                     String slug, String logo, boolean demo) {
}
