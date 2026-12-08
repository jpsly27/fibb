package org.fibb.domain.models.contenus;

import java.time.Instant;
import java.util.List;

public record Actualite(Long id, String slug, String titre, String chapo, Media image, List<Bloc> corps,
                        Instant publieLe, List<String> etiquettes, String rubrique, boolean demo) {
}
