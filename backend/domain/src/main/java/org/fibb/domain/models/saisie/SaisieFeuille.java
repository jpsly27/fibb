package org.fibb.domain.models.saisie;

import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.competitions.StatutMatch;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Ce que le statisticien saisit pour un match : le résultat officiel (ou le forfait), les scores par période et la
 * feuille de match, une ligne par joueur : complète, ou les seuls points du joueur (feuille « points par joueur »).
 * Les lignes sont facultatives : sans elles, le classement est à jour mais pas les statistiques individuelles.
 */
public record SaisieFeuille(StatutMatch statut, Integer scoreDomicile, Integer scoreExterieur, Long forfaitEquipeId,
                            List<Periode> periodes, List<LigneStat> lignes) {

    /** Score d'un match perdu par forfait (règlement FIBA). */
    public static final int SCORE_FORFAIT = 20;

    public SaisieFeuille {
        periodes = periodes == null ? List.of() : List.copyOf(periodes);
        lignes = lignes == null ? List.of() : List.copyOf(lignes);
    }

    /** Résultat déjà publié, repris pour une correction. */
    public static SaisieFeuille depuis(Match m, List<LigneStat> lignes) {
        return new SaisieFeuille(m.statut(), m.scoreDomicile(), m.scoreExterieur(), m.forfaitEquipeId(), m.periodes(),
                lignes);
    }

    /** Feuille vierge : match joué, rien de saisi. */
    public static SaisieFeuille vierge() {
        return new SaisieFeuille(StatutMatch.TERMINE, null, null, null, List.of(), List.of());
    }

    public boolean forfait() {
        return statut == StatutMatch.FORFAIT;
    }

    /**
     * Forme publiée : un forfait se règle à 20-0 sans période ni feuille ; sinon périodes triées et lignes rattachées
     * au match.
     */
    public SaisieFeuille normalisee(Match m) {
        if (forfait()) {
            boolean domicile = Objects.equals(forfaitEquipeId, m.domicileId());
            return new SaisieFeuille(statut, domicile ? 0 : SCORE_FORFAIT, domicile ? SCORE_FORFAIT : 0,
                    forfaitEquipeId, List.of(), List.of());
        }
        return new SaisieFeuille(statut, scoreDomicile, scoreExterieur, null,
                periodes.stream().sorted(Comparator.comparingInt(Periode::numero)).toList(),
                lignes.stream().map(l -> l.pourMatch(m.id())).toList());
    }

    /** Le match tel qu'il serait publié avec cette saisie (pour les contrôles). */
    public Match appliqueeA(Match m) {
        return new Match(m.id(), m.competitionId(), m.phase(), m.journee(), m.libellePhase(), m.dateHeure(), m.salle(),
                m.domicileId(), m.exterieurId(), statut, scoreDomicile, scoreExterieur,
                forfait() ? forfaitEquipeId : null, periodes, !lignes.isEmpty(), m.demo());
    }
}
