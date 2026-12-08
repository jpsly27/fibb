package org.fibb.domain.models.competitions;

/** Score d'un quart-temps (1 à 4) ou d'une prolongation (5 et plus). */
public record Periode(int numero, int domicile, int exterieur) {

    public String libelle() {
        return numero <= 4 ? "Q" + numero : "P" + (numero - 4);
    }
}
