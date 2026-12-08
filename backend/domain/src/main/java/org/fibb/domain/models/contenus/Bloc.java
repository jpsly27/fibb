package org.fibb.domain.models.contenus;

/** Bloc de texte d'un article ou d'une page : p, h (intertitre), li (puce), quote, strong (signature). */
public record Bloc(String type, String texte) {
}
