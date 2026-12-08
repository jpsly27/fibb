package org.fibb.domain.ports.driven;

import org.fibb.domain.models.competitions.StatutMatch;
import org.fibb.domain.models.saisie.Brouillon;
import org.fibb.domain.models.saisie.SaisieFeuille;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/** Écritures du back-office : brouillons, résultats publiés, calendrier. */
public interface SaisieRepo {

    Optional<Brouillon> brouillon(Long matchId);

    Map<Long, Brouillon> brouillons(Collection<Long> matchIds);

    void enregistrerBrouillon(Brouillon brouillon);

    void supprimerBrouillon(Long matchId);

    /** Remplace le résultat, les périodes et la feuille du match par la saisie (déjà normalisée). */
    void publier(Long matchId, SaisieFeuille saisie, Instant quand);

    void programmer(Long matchId, StatutMatch statut, LocalDateTime dateHeure, String salle, Instant quand);
}
