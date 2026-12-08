package org.fibb.domain.models.contenus;

import java.time.Instant;

public record Video(Long id, String slug, String titre, String youtubeId, String description, Media vignette,
                    Instant publieLe) {
}
