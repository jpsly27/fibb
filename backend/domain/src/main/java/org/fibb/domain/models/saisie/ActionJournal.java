package org.fibb.domain.models.saisie;

/** Actions tracées dans le journal du back-office. */
public enum ActionJournal {
    CONNEXION("Connexion"),
    BROUILLON("Brouillon enregistré"),
    ABANDON("Brouillon abandonné"),
    PUBLICATION("Résultat publié"),
    CORRECTION("Feuille corrigée"),
    REPORT("Match reporté"),
    PROGRAMMATION("Match reprogrammé");

    private final String libelle;

    ActionJournal(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
