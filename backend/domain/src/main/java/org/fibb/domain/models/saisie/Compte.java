package org.fibb.domain.models.saisie;

import java.time.Instant;

/** Compte du back-office (secrétariat de la fédération, statisticiens). */
public record Compte(Long id, String email, String nom, Role role, String motDePasseHache, boolean actif,
                     Instant derniereConnexion) {
}
