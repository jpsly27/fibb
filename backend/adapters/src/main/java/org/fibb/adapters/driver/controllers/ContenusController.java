package org.fibb.adapters.driver.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.fibb.adapters.responses.Convertisseur;
import org.fibb.adapters.responses.Reponses.AccueilDto;
import org.fibb.adapters.responses.Reponses.ActualiteResume;
import org.fibb.adapters.responses.Reponses.AlbumResume;
import org.fibb.adapters.responses.Reponses.EvenementResume;
import org.fibb.adapters.responses.Reponses.PageDto;
import org.fibb.domain.models.contenus.Actualite;
import org.fibb.domain.models.contenus.Album;
import org.fibb.domain.models.contenus.Evenement;
import org.fibb.domain.models.contenus.MembreOrganisation;
import org.fibb.domain.models.contenus.PageInstitutionnelle;
import org.fibb.domain.models.contenus.Selection;
import org.fibb.domain.models.contenus.Video;
import org.fibb.domain.models.vues.Vues;
import org.fibb.domain.ports.driver.ConsultationAccueil;
import org.fibb.domain.ports.driver.ConsultationContenus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Contenus")
@RestController
@RequestMapping("/api/v1")
public class ContenusController {

    private final ConsultationContenus contenus;
    private final ConsultationAccueil accueil;

    public ContenusController(ConsultationContenus contenus, ConsultationAccueil accueil) {
        this.contenus = contenus;
        this.accueil = accueil;
    }

    @Operation(summary = "Page d'accueil : derniers résultats, prochains matchs, classements N1, leaders, actualités")
    @GetMapping("/accueil")
    public AccueilDto accueil() {
        Vues.VueAccueil v = accueil.accueil();
        return new Convertisseur(v.refs()).accueil(v);
    }

    @Operation(summary = "Actualités, les plus récentes d'abord (filtrables par rubrique ou étiquette)")
    @GetMapping("/actualites")
    public PageDto<ActualiteResume> actualites(@RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "12") int taille,
                                               @RequestParam(required = false) String etiquette,
                                               @RequestParam(required = false) String rubrique) {
        return Convertisseur.page(contenus.actualites(page, taille, etiquette, rubrique), Convertisseur::actualite);
    }

    @GetMapping("/actualites/{slug}")
    public Actualite actualite(@PathVariable String slug) {
        return contenus.actualite(slug);
    }

    @Operation(summary = "FIBB TV : vidéos YouTube")
    @GetMapping("/videos")
    public PageDto<Video> videos(@RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "12") int taille) {
        return Convertisseur.page(contenus.videos(page, taille), v -> v);
    }

    @Operation(summary = "Photothèque")
    @GetMapping("/albums")
    public List<AlbumResume> albums() {
        return contenus.albums().stream().map(Convertisseur::album).toList();
    }

    @GetMapping("/albums/{slug}")
    public Album album(@PathVariable String slug) {
        return contenus.album(slug);
    }

    @Operation(summary = "Sélections nationales, des seniors aux catégories jeunes")
    @GetMapping("/selections")
    public List<Selection> selections() {
        return contenus.selections();
    }

    @GetMapping("/selections/{id}")
    public Selection selection(@PathVariable String id) {
        return contenus.selection(id);
    }

    @Operation(summary = "Événements : BAL, compétitions internationales, 3x3, finales")
    @GetMapping("/evenements")
    public List<EvenementResume> evenements() {
        return contenus.evenements().stream().map(Convertisseur::evenement).toList();
    }

    @GetMapping("/evenements/{slug}")
    public Evenement evenement(@PathVariable String slug) {
        return contenus.evenement(slug);
    }

    @Operation(summary = "Pages institutionnelles : presentation, mot-du-president, organisation, contact")
    @GetMapping("/pages/{code}")
    public PageInstitutionnelle page(@PathVariable String code) {
        return contenus.page(code);
    }

    @Operation(summary = "Organigramme de la fédération")
    @GetMapping("/organisation")
    public List<MembreOrganisation> organisation() {
        return contenus.organisation();
    }
}
