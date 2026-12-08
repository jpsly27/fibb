package org.fibb.adapters.securite;

import java.io.Serializable;

/** Ce que la session retient du compte connecté. Le rôle et l'état du compte sont relus à chaque requête. */
public record CompteConnecte(Long id, String nom) implements Serializable {
}
