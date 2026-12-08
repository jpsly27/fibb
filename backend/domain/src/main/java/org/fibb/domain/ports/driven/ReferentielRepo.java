package org.fibb.domain.ports.driven;

import org.fibb.domain.models.referentiel.Equipe;
import org.fibb.domain.models.referentiel.Joueur;
import org.fibb.domain.models.referentiel.Saison;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ReferentielRepo {

    List<Saison> saisons();

    Optional<Saison> saisonCourante();

    Optional<Equipe> equipe(Long id);

    Optional<Equipe> equipeParSlug(String slug);

    Map<Long, Equipe> equipes(Collection<Long> ids);

    Optional<Joueur> joueur(Long id);

    Optional<Joueur> joueurParSlug(String slug);

    Map<Long, Joueur> joueurs(Collection<Long> ids);

    List<Joueur> rechercherJoueurs(String texte, int limite);

    List<Equipe> rechercherEquipes(String texte, int limite);

    long nombreClubs();

    long nombreJoueurs();
}
