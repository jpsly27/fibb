package org.fibb.domain.models.saisie;

import java.time.Instant;

/** Feuille en cours de saisie : enregistrée, contrôlée, mais invisible sur le site tant qu'elle n'est pas publiée. */
public record Brouillon(Long matchId, SaisieFeuille saisie, Long compteId, String auteur, Instant majLe) {
}
