package org.fibb.domain.models.referentiel;

import java.time.LocalDate;

public record Joueur(Long id, String nomComplet, String slug, Genre genre, LocalDate dateNaissance, Integer age,
                     Integer tailleCm, String poste, String nationalite, String photo, boolean demo) {
}
