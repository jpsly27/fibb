package org.fibb.domain.models.contenus;

/** Image servie par le site : chemin public, dimensions, vignette éventuelle. */
public record Media(String src, Integer largeur, Integer hauteur, String vignette) {
}
