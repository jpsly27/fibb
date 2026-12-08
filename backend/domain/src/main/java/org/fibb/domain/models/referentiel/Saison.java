package org.fibb.domain.models.referentiel;

import java.time.LocalDate;

/** Saison sportive, identifiée par ses deux années : « 2026-2027 ». */
public record Saison(String id, String libelle, LocalDate debut, LocalDate fin, boolean courante) {
}
