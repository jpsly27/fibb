package org.fibb.domain.ports.driven;

import org.fibb.domain.models.commun.Page;
import org.fibb.domain.models.contenus.Actualite;
import org.fibb.domain.models.contenus.Album;
import org.fibb.domain.models.contenus.Evenement;
import org.fibb.domain.models.contenus.MembreOrganisation;
import org.fibb.domain.models.contenus.PageInstitutionnelle;
import org.fibb.domain.models.contenus.Selection;
import org.fibb.domain.models.contenus.Video;

import java.util.List;
import java.util.Optional;

public interface ContenusRepo {

    Page<Actualite> actualites(int page, int taille, String etiquette, String rubrique);

    Optional<Actualite> actualite(String slug);

    List<Actualite> rechercherActualites(String texte, int limite);

    Page<Video> videos(int page, int taille);

    List<Album> albums();

    Optional<Album> album(String slug);

    List<Selection> selections();

    Optional<Selection> selection(String id);

    List<Evenement> evenements();

    Optional<Evenement> evenement(String slug);

    Optional<PageInstitutionnelle> page(String code);

    List<MembreOrganisation> organisation();
}
