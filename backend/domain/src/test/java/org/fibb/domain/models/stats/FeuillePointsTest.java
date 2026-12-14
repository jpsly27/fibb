package org.fibb.domain.models.stats;

import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Feuilles « points par joueur » (ligues sans FIBA LiveStats) : seuls les points comptent, rien n'est inventé. */
class FeuillePointsTest {

    @Test
    void une_ligne_points_ne_donne_que_des_points() {
        LigneStat l = LigneStat.pointsSeulement(1L, 1L, 7L, 23);
        assertThat(l.detaillee()).isFalse();
        assertThat(l.points()).isEqualTo(23);
        assertThat(l.aJoue()).isTrue();
        assertThat(l.evaluation()).isZero();
        assertThat(l.categoriesADixOuPlus()).isZero();
        assertThat(CategorieStat.POINTS.surMatch(l)).isEqualTo(23);
        assertThat(CategorieStat.REBONDS.surMatch(l)).isNull();
        assertThat(CategorieStat.EVALUATION.surMatch(l)).isNull();
    }

    @Test
    void les_moyennes_hors_points_ne_comptent_que_les_feuilles_completes() {
        // Un match à feuille complète (10 pts, 8 rebonds), puis deux « points seulement » (20 et 30 pts).
        Totaux t = Totaux.de(List.of(Fabrique.ligne(1, 1, 7, 30, 5, 10, 0, 2, 0, 0, 8, 3, 2),
                LigneStat.pointsSeulement(2L, 1L, 7L, 20), LigneStat.pointsSeulement(3L, 1L, 7L, 30)));
        assertThat(t.matchs()).isEqualTo(3);
        assertThat(t.matchsDetailles()).isEqualTo(1);
        assertThat(t.points()).isEqualTo(60);
        assertThat(t.parMatch(t.points())).isEqualTo(20.0);
        assertThat(CategorieStat.REBONDS.valeur(t)).isEqualTo(8.0);
        assertThat(t.pctReel()).as("points des seuls tirs saisis").isEqualTo(Calculs.arrondi(100.0 * 10 / (2 * 12)));
    }

    @Test
    void une_ligue_sans_feuille_complete_n_a_que_des_leaders_aux_points() {
        List<LigneStat> lignes = new ArrayList<>();
        for (long m = 1; m <= 3; m++) {
            lignes.add(LigneStat.pointsSeulement(m, 1L, 11L, 20 + (int) m));
            lignes.add(LigneStat.pointsSeulement(m, 1L, 12L, 8));
            lignes.add(LigneStat.pointsSeulement(m, 2L, 21L, 15));
        }
        Map<Long, Match> matchs = Map.of();
        List<StatsJoueur> stats = CalculStats.parJoueur(lignes, matchs);
        var leaders = CalculStats.tousLesLeaders(stats, lignes, 5);
        assertThat(leaders.get(CategorieStat.POINTS)).extracting(Leader::joueurId).containsExactly(11L, 21L, 12L);
        assertThat(leaders.get(CategorieStat.EVALUATION)).isEmpty();
        assertThat(leaders.get(CategorieStat.REBONDS)).isEmpty();
        assertThat(leaders.get(CategorieStat.PCT_TIRS)).isEmpty();

        var records = CalculStats.recordsIndividuels(lignes, matchs, 3);
        assertThat(records.get(CategorieStat.POINTS)).first().extracting(Performance::valeur).isEqualTo(23.0);
        assertThat(records.get(CategorieStat.EVALUATION)).isEmpty();

        assertThat(CalculStats.meilleursDeLaJournee(lignes, matchs, 2))
                .allSatisfy(p -> assertThat(p.categorie()).isEqualTo(CategorieStat.POINTS));
    }

    @Test
    void la_somme_des_points_doit_faire_le_score() {
        Match m = Fabrique.match(1, 2, 61, 57, 1);
        List<LigneStat> lignes = List.of(LigneStat.pointsSeulement(m.id(), 1L, 11L, 40),
                LigneStat.pointsSeulement(m.id(), 1L, 12L, 19), LigneStat.pointsSeulement(m.id(), 2L, 21L, 57));
        assertThat(ControleFeuille.verifier(m, lignes)).extracting(Anomalie::code)
                .containsExactly("POINTS_INCOHERENTS");
    }
}
