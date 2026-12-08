package org.fibb.domain.ports.driver;

import org.fibb.domain.models.commun.Page;
import org.fibb.domain.models.contenus.Actualite;
import org.fibb.domain.models.contenus.Album;
import org.fibb.domain.models.contenus.Evenement;
import org.fibb.domain.models.contenus.MembreOrganisation;
import org.fibb.domain.models.contenus.PageInstitutionnelle;
import org.fibb.domain.models.contenus.Selection;
import org.fibb.domain.models.contenus.Video;

import java.util.List;

public interface ConsultationContenus {

    Page<Actualite> actualites(int page, int taille, String etiquette, String rubrique);

    Actualite actualite(String slug);

    Page<Video> videos(int page, int taille);

    List<Album> albums();

    Album album(String slug);

    List<Selection> selections();

    Selection selection(String id);

    List<Evenement> evenements();

    Evenement evenement(String slug);

    PageInstitutionnelle page(String code);

    List<MembreOrganisation> organisation();
}
