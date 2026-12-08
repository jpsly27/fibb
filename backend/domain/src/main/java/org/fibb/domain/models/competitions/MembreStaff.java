package org.fibb.domain.models.competitions;

public record MembreStaff(String competitionId, Long equipeId, String nom, String fonction, TypeStaff type) {

    public enum TypeStaff {
        TECHNIQUE,
        ADMINISTRATION
    }
}
