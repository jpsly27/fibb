package org.fibb.domain.models.competitions;

public enum StatutMatch {
    /** Programmé, pas encore joué. */
    PROGRAMME,
    /** Joué : le score est officiel. */
    TERMINE,
    /** Gagné par forfait (score 20-0 selon le règlement FIBA). */
    FORFAIT,
    /** Reporté à une date à fixer. */
    REPORTE;

    public boolean joue() {
        return this == TERMINE || this == FORFAIT;
    }
}
