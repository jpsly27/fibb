package org.fibb.domain.models.contenus;

import java.util.List;

public record PageInstitutionnelle(String code, String titre, List<Bloc> corps, Media image) {
}
