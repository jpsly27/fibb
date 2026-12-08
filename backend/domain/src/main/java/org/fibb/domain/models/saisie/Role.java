package org.fibb.domain.models.saisie;

/**
 * Rôles du back-office. Le statisticien saisit et publie les feuilles des matchs joués ; l'administrateur peut en
 * plus corriger une feuille déjà publiée et modifier le calendrier (report, nouvelle date).
 */
public enum Role {
    ADMINISTRATEUR("Administrateur"),
    STATISTICIEN("Statisticien");

    private final String libelle;

    Role(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
