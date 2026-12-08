package org.fibb.domain.services;

import org.fibb.domain.ddd.DomaineService;
import org.fibb.domain.exceptions.RessourceIntrouvableException;
import org.fibb.domain.models.commun.Page;
import org.fibb.domain.models.contenus.Actualite;
import org.fibb.domain.models.contenus.Album;
import org.fibb.domain.models.contenus.Evenement;
import org.fibb.domain.models.contenus.MembreOrganisation;
import org.fibb.domain.models.contenus.PageInstitutionnelle;
import org.fibb.domain.models.contenus.Selection;
import org.fibb.domain.models.contenus.Video;
import org.fibb.domain.ports.driven.ContenusRepo;
import org.fibb.domain.ports.driver.ConsultationContenus;

import java.util.List;

@DomaineService
public class ContenusService implements ConsultationContenus {

    private static final int TAILLE_MAX = 48;

    private final ContenusRepo contenus;

    public ContenusService(ContenusRepo contenus) {
        this.contenus = contenus;
    }

    @Override
    public Page<Actualite> actualites(int page, int taille, String etiquette, String rubrique) {
        return contenus.actualites(Math.max(0, page), Math.min(Math.max(1, taille), TAILLE_MAX), etiquette, rubrique);
    }

    @Override
    public Actualite actualite(String slug) {
        return contenus.actualite(slug).orElseThrow(() -> new RessourceIntrouvableException("Actualité", slug));
    }

    @Override
    public Page<Video> videos(int page, int taille) {
        return contenus.videos(Math.max(0, page), Math.min(Math.max(1, taille), TAILLE_MAX));
    }

    @Override
    public List<Album> albums() {
        return contenus.albums();
    }

    @Override
    public Album album(String slug) {
        return contenus.album(slug).orElseThrow(() -> new RessourceIntrouvableException("Album", slug));
    }

    @Override
    public List<Selection> selections() {
        return contenus.selections();
    }

    @Override
    public Selection selection(String id) {
        return contenus.selection(id).orElseThrow(() -> new RessourceIntrouvableException("Sélection", id));
    }

    @Override
    public List<Evenement> evenements() {
        return contenus.evenements();
    }

    @Override
    public Evenement evenement(String slug) {
        return contenus.evenement(slug).orElseThrow(() -> new RessourceIntrouvableException("Événement", slug));
    }

    @Override
    public PageInstitutionnelle page(String code) {
        return contenus.page(code).orElseThrow(() -> new RessourceIntrouvableException("Page", code));
    }

    @Override
    public List<MembreOrganisation> organisation() {
        return contenus.organisation();
    }
}
