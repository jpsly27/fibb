package org.fibb.domain.models.stats;

import org.fibb.domain.models.competitions.Match;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CalculClassementTest {

    private static List<Long> ordre(List<LigneClassement> c) {
        return c.stream().map(LigneClassement::equipeId).toList();
    }

    private static LigneClassement de(List<LigneClassement> c, long equipe) {
        return c.stream().filter(l -> l.equipeId() == equipe).findFirst().orElseThrow();
    }

    @Test
    void victoire_2_points_defaite_1_point_forfait_0() {
        List<Match> matchs = List.of(
                Fabrique.match(1, 2, 80, 70, 1),
                Fabrique.forfait(3, 2, 3, 2),
                Fabrique.match(1, 3, 60, 65, 3));
        List<LigneClassement> c = CalculClassement.calculer(List.of(1L, 2L, 3L), matchs);
        assertThat(de(c, 3).points()).isEqualTo(2); // 1 victoire (2) + 1 forfait (0)
        assertThat(de(c, 3).forfaits()).isEqualTo(1);
        assertThat(de(c, 2).points()).isEqualTo(3); // 1 défaite (1) + 1 victoire par forfait (2)
        assertThat(de(c, 1).points()).isEqualTo(3);
        assertThat(de(c, 1).forme()).containsExactly("D", "V");
        assertThat(de(c, 1).serie()).isEqualTo("1D");
    }

    @Test
    void une_equipe_sans_match_joue_figure_au_classement() {
        List<LigneClassement> c = CalculClassement.calculer(List.of(1L, 2L, 9L), List.of(Fabrique.match(1, 2, 80, 70, 1)));
        assertThat(c).hasSize(3);
        assertThat(de(c, 9).joues()).isZero();
    }

    @Test
    void deux_equipes_a_egalite_departagees_par_la_confrontation_directe() {
        // 1 et 2 : même bilan, 1 a une bien meilleure différence générale, mais 2 a battu 1.
        List<Match> matchs = List.of(
                Fabrique.match(1, 3, 100, 50, 1),
                Fabrique.match(2, 1, 70, 69, 2),
                Fabrique.match(3, 2, 75, 60, 3),
                Fabrique.match(1, 4, 90, 60, 4),
                Fabrique.match(2, 4, 61, 60, 5),
                Fabrique.match(4, 3, 70, 60, 6));
        List<LigneClassement> c = CalculClassement.calculer(List.of(1L, 2L, 3L, 4L), matchs);
        assertThat(c.get(0).points()).isEqualTo(c.get(1).points());
        assertThat(ordre(c).subList(0, 2)).containsExactly(2L, 1L);
    }

    @Test
    void trois_equipes_a_egalite_on_repart_du_premier_critere_pour_celles_encore_a_egalite() {
        // Triangle : 1 bat 2 de 10, 2 bat 3 de 15, 3 bat 1 de 5.
        // Différence particulière : 1 = +5, 2 = +5, 3 = −10 → 3 est dernier.
        // 1 et 2 encore à égalité : on repart du 1er critère entre eux seuls → 1 a battu 2.
        // (Sans ce retour au 1er critère, les points marqués particuliers placeraient 2 devant 1 : 145 contre 120.)
        List<Match> matchs = List.of(
                Fabrique.match(1, 2, 60, 50, 1),
                Fabrique.match(2, 3, 95, 80, 2),
                Fabrique.match(3, 1, 65, 60, 3));
        List<LigneClassement> c = CalculClassement.calculer(List.of(1L, 2L, 3L), matchs);
        assertThat(c).extracting(LigneClassement::points).containsOnly(3);
        assertThat(ordre(c)).containsExactly(1L, 2L, 3L);
    }

    @Test
    void evolution_des_places_depuis_la_journee_precedente() {
        List<Match> matchs = List.of(
                Fabrique.match(1, 2, 80, 70, 1),
                Fabrique.match(3, 4, 80, 79, 1),
                Fabrique.match(4, 1, 90, 60, 2),
                Fabrique.match(2, 3, 85, 60, 2));
        List<LigneClassement> c = CalculClassement.calculerAvecEvolution(List.of(1L, 2L, 3L, 4L), matchs);
        // Après J1 : 1 (diff +10), 3 (+1), 4 (−1), 2 (−10). Après J2 : tous à 3 points.
        assertThat(c).allSatisfy(l -> assertThat(l.evolution()).isNotNull());
        int avant = 1;
        assertThat(de(c, 1).evolution()).isEqualTo(avant - de(c, 1).rang());
    }
}
