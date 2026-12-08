package org.fibb.domain.models.competitions;

public enum Phase {
    SAISON_REGULIERE("Saison régulière", 0),
    HUITIEME("Huitièmes de finale", 1),
    QUART("Quarts de finale", 2),
    DEMI("Demi-finales", 3),
    PETITE_FINALE("Match pour la 3e place", 4),
    FINALE("Finale", 5);

    private final String libelle;
    private final int ordre;

    Phase(String libelle, int ordre) {
        this.libelle = libelle;
        this.ordre = ordre;
    }

    public String libelle() {
        return libelle;
    }

    public int ordre() {
        return ordre;
    }

    public boolean playoffs() {
        return this != SAISON_REGULIERE;
    }
}
