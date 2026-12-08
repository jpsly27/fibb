package org.fibb.domain.models.referentiel;

/** Les cinq divisions du championnat national et leur nom officiel (saison 2026-2027). */
public enum Division {
    N1("Ligue d'Or", 1),
    N2("Ligue d'Argent", 2),
    N3("Ligue de Bronze", 3),
    N4("Ligue de Platine", 4),
    ESPOIRS("Espoirs", 5);

    private final String libelle;
    private final int ordre;

    Division(String libelle, int ordre) {
        this.libelle = libelle;
        this.ordre = ordre;
    }

    public String libelle() {
        return libelle;
    }

    public int ordre() {
        return ordre;
    }
}
