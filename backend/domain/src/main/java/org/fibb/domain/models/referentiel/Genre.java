package org.fibb.domain.models.referentiel;

public enum Genre {
    HOMMES("Hommes"),
    DAMES("Dames");

    private final String libelle;

    Genre(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
