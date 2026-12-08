package org.fibb.domain.models.competitions;

/** Équipe engagée dans une compétition (avec son groupe éventuel). */
public record Participation(String competitionId, Long equipeId, String groupe) {
}
