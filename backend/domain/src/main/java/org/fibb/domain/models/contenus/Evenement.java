package org.fibb.domain.models.contenus;

import java.time.LocalDate;
import java.util.List;

/** BAL, compétitions internationales, 3x3, finales nationales… */
public record Evenement(Long id, String slug, String titre, String type, String lieu, String ville, LocalDate debut,
                        LocalDate fin, String resume, List<Bloc> description, Media image, String lien,
                        boolean demo) {
}
