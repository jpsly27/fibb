package org.fibb.domain.models.saisie;

import org.fibb.domain.exceptions.DonneesInvalidesException;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.competitions.Phase;
import org.fibb.domain.models.competitions.StatutMatch;
import org.fibb.domain.models.stats.Anomalie;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ControleSaisieTest {

    private static final long DOM = 1;
    private static final long EXT = 2;
    private static final LocalDateTime LUNDI = LocalDateTime.of(2026, 12, 7, 9, 0);
    private static final Match SAMEDI = new Match(10L, "n2", Phase.SAISON_REGULIERE, 9, "Journée 9",
            LocalDateTime.of(2026, 12, 5, 16, 0), "Gymnase", DOM, EXT, StatutMatch.PROGRAMME, null, null, null,
            List.of(), false, true);

    /** 5 joueurs par équipe, 40 minutes chacun, points répartis pour faire le score. */
    private static List<LigneStat> feuille(int pointsDom, int pointsExt) {
        List<LigneStat> lignes = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            lignes.add(ligne(DOM, 100 + i, i == 0 ? pointsDom - 4 * 8 : 8));
            lignes.add(ligne(EXT, 200 + i, i == 0 ? pointsExt - 4 * 8 : 8));
        }
        return lignes;
    }

    /** Points marqués en paniers à 2 points (plus un lancer franc si impair). */
    private static LigneStat ligne(long equipe, long joueur, int points) {
        int lf = points % 2;
        return new LigneStat(null, equipe, joueur, true, 40, points / 2, points / 2 + 3, 0, 1, lf, lf, 1, 4, 2, 1, 1,
                0, 2, 1, null);
    }

    private static List<Periode> quarts(int dom, int ext) {
        return List.of(new Periode(1, dom - 3 * (dom / 4), ext - 3 * (ext / 4)), new Periode(2, dom / 4, ext / 4),
                new Periode(3, dom / 4, ext / 4), new Periode(4, dom / 4, ext / 4));
    }

    private static List<String> codes(List<Anomalie> anomalies) {
        return anomalies.stream().map(Anomalie::code).toList();
    }

    @Test
    void une_feuille_coherente_est_publiable() {
        SaisieFeuille s = new SaisieFeuille(StatutMatch.TERMINE, 78, 71, null, quarts(78, 71), feuille(78, 71));
        List<Anomalie> anomalies = ControleSaisie.verifier(SAMEDI, s, LUNDI);
        assertThat(anomalies).isEmpty();
        assertThat(ControleSaisie.publiable(anomalies)).isTrue();
    }

    @Test
    void une_faute_de_frappe_sur_les_points_bloque_la_publication() {
        List<LigneStat> lignes = new ArrayList<>(feuille(78, 71));
        LigneStat l = lignes.get(0);
        lignes.set(0, ligne(l.equipeId(), l.joueurId(), l.points() + 4));
        SaisieFeuille s = new SaisieFeuille(StatutMatch.TERMINE, 78, 71, null, quarts(78, 71), lignes);
        List<Anomalie> anomalies = ControleSaisie.verifier(SAMEDI, s, LUNDI);
        assertThat(codes(anomalies)).containsExactly("POINTS_INCOHERENTS");
        assertThat(anomalies.get(0).message()).contains("(82)").contains("(78)");
        assertThat(ControleSaisie.publiable(anomalies)).isFalse();
    }

    @Test
    void un_match_ne_finit_pas_sur_une_egalite() {
        SaisieFeuille s = new SaisieFeuille(StatutMatch.TERMINE, 70, 70, null, List.of(), List.of());
        assertThat(codes(ControleSaisie.verifier(SAMEDI, s, LUNDI)))
                .contains("EGALITE", "PERIODES_NON_SAISIES", "STATISTIQUES_NON_SAISIES");
    }

    @Test
    void une_prolongation_suppose_l_egalite_apres_quatre_quarts_temps() {
        List<Periode> periodes = new ArrayList<>(quarts(70, 66));
        periodes.add(new Periode(5, 8, 4));
        SaisieFeuille s = new SaisieFeuille(StatutMatch.TERMINE, 78, 70, null, periodes, List.of());
        assertThat(codes(ControleSaisie.verifier(SAMEDI, s, LUNDI))).contains("PROLONGATION_INJUSTIFIEE");
    }

    @Test
    void le_score_seul_suffit_au_classement_avec_une_alerte() {
        SaisieFeuille s = new SaisieFeuille(StatutMatch.TERMINE, 64, 59, null, quarts(64, 59), List.of());
        List<Anomalie> anomalies = ControleSaisie.verifier(SAMEDI, s, LUNDI);
        assertThat(codes(anomalies)).containsExactly("STATISTIQUES_NON_SAISIES");
        assertThat(ControleSaisie.publiable(anomalies)).isTrue();
    }

    @Test
    void on_ne_publie_pas_un_match_qui_n_a_pas_eu_lieu() {
        SaisieFeuille s = new SaisieFeuille(StatutMatch.TERMINE, 64, 59, null, quarts(64, 59), List.of());
        assertThat(codes(ControleSaisie.verifier(SAMEDI, s, SAMEDI.dateHeure().minusHours(2))))
                .contains("MATCH_A_VENIR");
    }

    @Test
    void un_forfait_se_publie_a_20_0_sans_feuille() {
        SaisieFeuille s = new SaisieFeuille(StatutMatch.FORFAIT, null, null, EXT, List.of(), feuille(78, 71));
        ControleSaisie.exigerValide(SAMEDI, s, Set.of(), Set.of());
        assertThat(ControleSaisie.verifier(SAMEDI, s, LUNDI)).isEmpty();
        SaisieFeuille publiee = s.normalisee(SAMEDI);
        assertThat(publiee.scoreDomicile()).isEqualTo(20);
        assertThat(publiee.scoreExterieur()).isZero();
        assertThat(publiee.lignes()).isEmpty();
    }

    @Test
    void un_joueur_hors_effectif_est_refuse_meme_en_brouillon() {
        SaisieFeuille s = new SaisieFeuille(StatutMatch.TERMINE, 78, 71, null, quarts(78, 71), feuille(78, 71));
        Set<Long> dom = Set.of(100L, 101L, 102L, 103L, 104L);
        Set<Long> ext = Set.of(200L, 201L, 202L, 203L);
        assertThatThrownBy(() -> ControleSaisie.exigerValide(SAMEDI, s, dom, ext))
                .isInstanceOf(DonneesInvalidesException.class)
                .hasMessageContaining("effectif");
    }

    @Test
    void les_lignes_publiees_sont_rattachees_au_match() {
        SaisieFeuille s = new SaisieFeuille(StatutMatch.TERMINE, 78, 71, null, quarts(78, 71), feuille(78, 71));
        assertThat(s.normalisee(SAMEDI).lignes()).allSatisfy(l -> assertThat(l.matchId()).isEqualTo(10L));
    }

    @Test
    void l_etat_de_saisie_suit_le_calendrier() {
        assertThat(EtatSaisie.de(SAMEDI, false, LUNDI)).isEqualTo(EtatSaisie.A_SAISIR);
        assertThat(EtatSaisie.de(SAMEDI, true, LUNDI)).isEqualTo(EtatSaisie.BROUILLON);
        assertThat(EtatSaisie.de(SAMEDI, false, SAMEDI.dateHeure().minusDays(1))).isEqualTo(EtatSaisie.A_VENIR);
    }

    @Test
    void une_feuille_points_par_joueur_se_publie() {
        List<LigneStat> lignes = List.of(LigneStat.pointsSeulement(null, DOM, 100L, 40),
                LigneStat.pointsSeulement(null, DOM, 101L, 21), LigneStat.pointsSeulement(null, EXT, 200L, 0),
                LigneStat.pointsSeulement(null, EXT, 201L, 57));
        SaisieFeuille s = new SaisieFeuille(StatutMatch.TERMINE, 61, 57, null, quarts(61, 57), lignes);
        ControleSaisie.exigerValide(SAMEDI, s, Set.of(100L, 101L), Set.of(200L, 201L));
        assertThat(ControleSaisie.verifier(SAMEDI, s, LUNDI)).isEmpty();
    }

    @Test
    void une_feuille_ne_melange_pas_lignes_completes_et_points_seuls() {
        List<LigneStat> lignes = List.of(ligne(DOM, 100L, 61), LigneStat.pointsSeulement(null, EXT, 200L, 57));
        SaisieFeuille s = new SaisieFeuille(StatutMatch.TERMINE, 61, 57, null, quarts(61, 57), lignes);
        assertThatThrownBy(() -> ControleSaisie.exigerValide(SAMEDI, s, Set.of(100L), Set.of(200L)))
                .isInstanceOf(DonneesInvalidesException.class).hasMessageContaining("pas les deux");
    }
}
