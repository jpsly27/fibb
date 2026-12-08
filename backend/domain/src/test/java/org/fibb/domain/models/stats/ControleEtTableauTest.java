package org.fibb.domain.models.stats;

import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.competitions.Phase;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ControleEtTableauTest {

    @Test
    void une_feuille_dont_les_points_ne_correspondent_pas_au_score_est_bloquee() {
        Match m = Fabrique.match(1, 2, 10, 5, 1);
        List<LigneStat> lignes = List.of(
                Fabrique.ligne(m.id(), 1, 11, 40, 4, 6, 0, 0, 0, 0, 0, 0, 0),   // 8 points au lieu de 10
                Fabrique.ligne(m.id(), 2, 21, 40, 1, 3, 1, 2, 0, 0, 0, 0, 0));  // 5 points : correct
        List<Anomalie> anomalies = ControleFeuille.verifier(m, lignes);
        assertThat(anomalies).extracting(Anomalie::code).contains("POINTS_INCOHERENTS");
        assertThat(anomalies).filteredOn(a -> a.code().equals("POINTS_INCOHERENTS"))
                .extracting(Anomalie::equipeId).containsExactly(1L);
        assertThat(ControleFeuille.publiable(anomalies)).isFalse();
    }

    @Test
    void quarts_temps_et_tirs_impossibles() {
        Match m = Fabrique.avecPeriodes(Fabrique.match(1, 2, 60, 50, 1),
                List.of(new Periode(1, 15, 10), new Periode(2, 15, 10), new Periode(3, 15, 10), new Periode(4, 14, 20)));
        LigneStat impossible = new LigneStat(m.id(), 1L, 11L, true, 30, 5, 4, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 6, 0, null);
        List<Anomalie> a = ControleFeuille.verifier(m, List.of(impossible));
        assertThat(a).extracting(Anomalie::code)
                .contains("PERIODES_INCOHERENTES", "TIRS_IMPOSSIBLES", "FAUTES_IMPOSSIBLES", "FEUILLE_MANQUANTE");
    }

    @Test
    void tableau_final_avec_series_au_meilleur_des_trois() {
        List<Match> matchs = List.of(
                Fabrique.playoff(Phase.DEMI, 1, 4, 70, 60, 1),
                Fabrique.playoff(Phase.DEMI, 2, 3, 70, 72, 1),
                Fabrique.playoff(Phase.FINALE, 1, 3, 60, 66, 5),
                Fabrique.playoff(Phase.FINALE, 3, 1, 59, 70, 7),
                Fabrique.playoff(Phase.FINALE, 1, 3, 80, 75, 9));
        List<TableauFinal.Tour> tours = TableauFinal.construire(matchs, Map.of(Phase.FINALE, 2));
        assertThat(tours).extracting(TableauFinal.Tour::phase).containsExactly(Phase.DEMI, Phase.FINALE);
        TableauFinal.Serie finale = tours.get(1).series().get(0);
        assertThat(finale.victoiresA()).isEqualTo(2);
        assertThat(finale.victoiresB()).isEqualTo(1);
        assertThat(TableauFinal.champion(tours)).isEqualTo(1L);
    }

    @Test
    void leaders_avec_minimum_de_matchs_et_de_tentatives() {
        Match m1 = Fabrique.match(1, 2, 0, 0, 1);
        Match m2 = Fabrique.match(1, 2, 0, 0, 2);
        Match m3 = Fabrique.match(1, 2, 0, 0, 3);
        List<LigneStat> lignes = List.of(
                // Joueur 10 : 3 matchs, 20 pts de moyenne
                Fabrique.ligne(m1.id(), 1, 10, 30, 10, 20, 0, 0, 0, 0, 5, 2, 1),
                Fabrique.ligne(m2.id(), 1, 10, 30, 10, 20, 0, 0, 0, 0, 5, 2, 1),
                Fabrique.ligne(m3.id(), 1, 10, 30, 10, 20, 0, 0, 0, 0, 5, 2, 1),
                // Joueur 11 : 1 seul match à 40 pts → pas classable (moins de 40 % des 3 matchs)
                Fabrique.ligne(m1.id(), 1, 11, 30, 20, 25, 0, 0, 0, 0, 2, 0, 0),
                // Joueur 12 : 1/1 aux tirs → pas classé à l'adresse
                Fabrique.ligne(m1.id(), 1, 12, 5, 1, 1, 0, 0, 0, 0, 0, 0, 0),
                Fabrique.ligne(m2.id(), 1, 12, 5, 0, 0, 0, 0, 0, 0, 0, 0, 0),
                Fabrique.ligne(m3.id(), 1, 12, 5, 0, 0, 0, 0, 0, 0, 0, 0, 0));
        Map<Long, Match> matchs = CalculStats.index(List.of(m1, m2, m3), Match::id);
        List<StatsJoueur> stats = CalculStats.parJoueur(lignes, matchs);
        Map<Long, Integer> feuilles = CalculStats.feuillesParEquipe(lignes);
        assertThat(CalculStats.leaders(CategorieStat.POINTS, stats, feuilles, 5))
                .extracting(Leader::joueurId).startsWith(10L).doesNotContain(11L);
        assertThat(CalculStats.leaders(CategorieStat.PCT_TIRS, stats, feuilles, 5))
                .extracting(Leader::joueurId).containsExactly(10L);
        assertThat(CalculStats.recordsIndividuels(lignes, matchs, 1).get(CategorieStat.POINTS))
                .extracting(Performance::joueurId).containsExactly(11L);
    }
}
