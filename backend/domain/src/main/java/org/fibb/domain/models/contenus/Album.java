package org.fibb.domain.models.contenus;

import java.time.Instant;
import java.util.List;

public record Album(Long id, String slug, String titre, String description, Instant publieLe, int nombrePhotos,
                    Media couverture, List<Media> photos) {
}
