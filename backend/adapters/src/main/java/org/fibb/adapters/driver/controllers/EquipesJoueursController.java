package org.fibb.adapters.driver.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.fibb.adapters.responses.Convertisseur;
import org.fibb.adapters.responses.Reponses.FicheEquipeDto;
import org.fibb.adapters.responses.Reponses.FicheJoueurDto;
import org.fibb.adapters.responses.Reponses.RechercheDto;
import org.fibb.domain.models.vues.Vues;
import org.fibb.domain.ports.driver.ConsultationEquipesJoueurs;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Équipes et joueurs")
@RestController
@RequestMapping("/api/v1")
public class EquipesJoueursController {

    private final ConsultationEquipesJoueurs consultation;

    public EquipesJoueursController(ConsultationEquipesJoueurs consultation) {
        this.consultation = consultation;
    }

    @Operation(summary = "Fiche équipe : classement, effectif, staff, calendrier, statistiques")
    @GetMapping("/equipes/{slugOuId}")
    public FicheEquipeDto equipe(@PathVariable String slugOuId, @RequestParam(required = false) String competition) {
        Vues.FicheEquipe f = consultation.equipe(slugOuId, competition);
        return new Convertisseur(f.refs()).ficheEquipe(f);
    }

    @Operation(summary = "Fiche joueur : carrière, moyennes par saison, journal de matchs, meilleures performances")
    @GetMapping("/joueurs/{slugOuId}")
    public FicheJoueurDto joueur(@PathVariable String slugOuId) {
        Vues.FicheJoueur f = consultation.joueur(slugOuId);
        return new Convertisseur(f.refs()).ficheJoueur(f);
    }

    @Operation(summary = "Recherche de joueurs, d'équipes et d'actualités")
    @GetMapping("/recherche")
    public RechercheDto rechercher(@RequestParam(defaultValue = "") String q) {
        return new Convertisseur(null).recherche(consultation.rechercher(q));
    }
}
