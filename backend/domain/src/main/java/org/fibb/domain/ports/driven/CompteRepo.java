package org.fibb.domain.ports.driven;

import org.fibb.domain.models.saisie.Compte;
import org.fibb.domain.models.saisie.Role;

import java.time.Instant;
import java.util.Optional;

public interface CompteRepo {

    /** Recherche insensible à la casse. */
    Optional<Compte> parEmail(String email);

    Optional<Compte> parId(Long id);

    long creer(String email, String nom, Role role, String motDePasseHache);

    void connexionReussie(Long id, Instant quand);

    long nombre();
}
