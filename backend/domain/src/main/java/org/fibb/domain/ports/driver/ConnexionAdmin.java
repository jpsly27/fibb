package org.fibb.domain.ports.driver;

import org.fibb.domain.models.saisie.Compte;

import java.util.Optional;

public interface ConnexionAdmin {

    /** Vérifie l'adresse et le mot de passe ; la connexion est journalisée. */
    Compte connecter(String email, String motDePasse);

    Optional<Compte> compteActif(Long id);
}
