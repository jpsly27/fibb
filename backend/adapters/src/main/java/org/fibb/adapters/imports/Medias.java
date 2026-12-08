package org.fibb.adapters.imports;

import org.fibb.domain.models.contenus.Media;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Images optimisées (data/web/manifest.json) : chemin d'origine → fichier WebP servi sous /media. */
public final class Medias {

    private final JsonNode manifest;

    public Medias(Path dossierMedias, ObjectMapper json) {
        Path fichier = dossierMedias.resolve("manifest.json");
        this.manifest = Files.exists(fichier) ? json.readTree(fichier.toFile()) : json.createObjectNode();
    }

    public Optional<Media> media(String cheminOrigine) {
        if (cheminOrigine == null || cheminOrigine.isBlank()) {
            return Optional.empty();
        }
        JsonNode e = manifest.get(cheminOrigine);
        if (e == null || e.isNull()) {
            return Optional.empty();
        }
        String vignette = e.hasNonNull("thumb") ? "/media/" + e.get("thumb").asString() : null;
        return Optional.of(new Media("/media/" + e.get("src").asString(), e.get("w").asInt(), e.get("h").asInt(), vignette));
    }
}
