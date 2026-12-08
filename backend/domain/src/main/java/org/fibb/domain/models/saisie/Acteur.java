package org.fibb.domain.models.saisie;

/** Auteur d'une action du back-office, tel qu'il apparaît dans le journal. */
public record Acteur(Long compteId, String nom, Role role) {

    public static Acteur de(Compte compte) {
        return new Acteur(compte.id(), compte.nom(), compte.role());
    }

    public boolean administrateur() {
        return role == Role.ADMINISTRATEUR;
    }
}
