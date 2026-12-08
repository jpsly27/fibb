package org.fibb.domain.models.saisie;

import java.time.Instant;

/** Ligne du journal : qui a fait quoi, quand, sur quel match. */
public record EntreeJournal(Long id, Instant quand, Long compteId, String auteur, ActionJournal action, Long matchId,
                            String resume) {
}
