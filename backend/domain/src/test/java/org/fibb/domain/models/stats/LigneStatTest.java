package org.fibb.domain.models.stats;

import org.fibb.domain.models.competitions.LigneStat;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LigneStatTest {

    @Test
    void les_points_et_l_evaluation_se_calculent_a_partir_des_tirs() {
        // 5/9 à 2 pts, 2/6 à 3 pts, 3/4 aux LF, 2 RO + 6 RD, 4 PD, 3 BP, 2 IN, 1 CTR
        LigneStat l = new LigneStat(1L, 1L, 1L, true, 30, 5, 9, 2, 6, 3, 4, 2, 6, 4, 3, 2, 1, 2, 3, 5);
        assertThat(l.points()).isEqualTo(19);
        assertThat(l.rebonds()).isEqualTo(8);
        // 19 + 8 + 4 + 2 + 1 − (15 − 7) − (4 − 3) − 3 = 22
        assertThat(l.evaluation()).isEqualTo(22);
        assertThat(l.categoriesADixOuPlus()).isEqualTo(1);
    }

    @Test
    void double_double_et_triple_double() {
        LigneStat tripleDouble = new LigneStat(1L, 1L, 1L, true, 38, 6, 12, 0, 1, 0, 0, 3, 8, 10, 2, 0, 0, 1, 0, null);
        assertThat(tripleDouble.points()).isEqualTo(12);
        Totaux t = Totaux.de(List.of(tripleDouble));
        assertThat(t.doubleDoubles()).isEqualTo(1);
        assertThat(t.tripleDoubles()).isEqualTo(1);
    }

    @Test
    void pourcentages_et_moyennes() {
        Totaux t = Totaux.de(List.of(
                Fabrique.ligne(1, 1, 1, 20, 4, 8, 1, 4, 2, 2, 5, 1, 0),
                Fabrique.ligne(2, 1, 1, 25, 3, 6, 2, 4, 0, 2, 3, 3, 1)));
        assertThat(t.matchs()).isEqualTo(2);
        assertThat(t.points()).isEqualTo(13 + 12);
        assertThat(t.parMatch(t.points())).isEqualTo(12.5);
        assertThat(t.pctTirs()).isEqualTo(45.5); // 10/22
        assertThat(t.pct3()).isEqualTo(37.5); // 3/8
        assertThat(t.pctLf()).isEqualTo(50.0);
        assertThat(t.pctEffectif()).isEqualTo(52.3); // (10 + 1,5) / 22
    }

    @Test
    void un_joueur_inscrit_qui_n_a_pas_joue_ne_compte_pas_de_match() {
        Totaux t = Totaux.de(List.of(Fabrique.ligne(1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)));
        assertThat(t.matchs()).isZero();
    }
}
