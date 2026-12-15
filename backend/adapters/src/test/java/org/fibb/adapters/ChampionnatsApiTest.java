package org.fibb.adapters;

import org.fibb.adapters.responses.ErreurApi;
import org.fibb.adapters.responses.Reponses.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API publique de bout en bout : import des données du site actuel et de la saison de démonstration dans un
 * PostgreSQL jetable, puis vérification des calculs (classement FIBA, statistiques, leaders, phase finale,
 * contrôles des feuilles de match) à travers les réponses JSON.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class ChampionnatsApiTest {

    private static final String API = "/api/v1";
    private static final String N1_HOMMES = "n1-hommes-2026-2027";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    @Test
    void la_saison_2026_2027_suit_les_ligues_de_la_fibb() throws Exception {
        List<SaisonDto> saisons = lire("/saisons", new TypeReference<>() {
        });
        assertThat(saisons).filteredOn(SaisonDto::courante).extracting(SaisonDto::id).containsExactly("2026-2027");

        List<ResumeCompetitionDto> competitions = lire("/competitions", new TypeReference<>() {
        });
        Set<String> divisions = competitions.stream()
                .map(r -> r.competition().division() + "-" + r.competition().genre()).collect(Collectors.toSet());
        // Ligue de Platine (N4) : pas de championnat Dames en 2026-2027.
        assertThat(divisions).containsExactlyInAnyOrder("N1-HOMMES", "N1-DAMES", "N2-HOMMES", "N2-DAMES",
                "N3-HOMMES", "N3-DAMES", "N4-HOMMES", "ESPOIRS-HOMMES", "ESPOIRS-DAMES");
        assertThat(competitions).filteredOn(r -> r.competition().id().equals(N1_HOMMES))
                .extracting(r -> r.competition().nom()).containsExactly("Ligue d'Or Hommes");
        assertThat(competitions).allSatisfy(r -> {
            assertThat(r.matchsJoues()).isPositive().isLessThan(r.matchsTotal());
            assertThat(r.journeeCourante()).isNotNull();
        });
    }

    @Test
    void les_classements_appliquent_le_bareme_fiba() throws Exception {
        List<ResumeCompetitionDto> competitions = lire("/competitions", new TypeReference<>() {
        });
        for (ResumeCompetitionDto r : competitions) {
            ClassementDto classement = lire("/competitions/" + r.competition().id() + "/classement", ClassementDto.class);
            int victoires = 0;
            for (GroupeClassement groupe : classement.groupes()) {
                List<LigneClassementDto> lignes = groupe.lignes();
                for (int i = 0; i < lignes.size(); i++) {
                    LigneClassementDto l = lignes.get(i);
                    // 2 points la victoire, 1 la défaite, 0 le forfait.
                    assertThat(l.points()).isEqualTo(2 * l.victoires() + (l.defaites() - l.forfaits()));
                    assertThat(l.joues()).isEqualTo(l.victoires() + l.defaites());
                    assertThat(l.difference()).isEqualTo(l.pointsMarques() - l.pointsEncaisses());
                    assertThat(l.rang()).isEqualTo(i + 1);
                    if (i > 0) {
                        assertThat(l.points()).isLessThanOrEqualTo(lignes.get(i - 1).points());
                    }
                    victoires += l.victoires();
                }
            }
            assertThat(victoires).as("une victoire par match joué en %s", r.competition().id())
                    .isEqualTo(r.matchsJoues());
        }
    }

    @Test
    void la_ligue_d_or_reprend_les_resultats_publies_par_la_fibb() throws Exception {
        List<MatchDto> journee1 = lire("/competitions/" + N1_HOMMES + "/matchs?journee=1", new TypeReference<>() {
        });
        assertThat(journee1).anySatisfy(m -> {
            assertThat(m.domicile().nomCourt()).isEqualTo("CBA");
            assertThat(m.exterieur().nomCourt()).isEqualTo("SOA");
            assertThat(m.scoreDomicile()).isEqualTo(66);
            assertThat(m.scoreExterieur()).isEqualTo(75);
        });
        List<MatchDto> journee6 = lire("/competitions/" + N1_HOMMES + "/matchs?journee=6", new TypeReference<>() {
        });
        assertThat(journee6).hasSize(6).anySatisfy(m -> {
            assertThat(m.domicile().nomCourt()).isEqualTo("ABC");
            assertThat(m.exterieur().nomCourt()).isEqualTo("JCA");
            assertThat(m.scoreDomicile()).isEqualTo(59);
            assertThat(m.scoreExterieur()).isEqualTo(58);
        });
        ClassementDto hommes = lire("/competitions/" + N1_HOMMES + "/classement", ClassementDto.class);
        assertThat(hommes.groupes().get(0).lignes().get(0)).satisfies(l -> {
            assertThat(l.equipe().nomCourt()).isEqualTo("HYPERSONICS");
            assertThat(l.victoires()).isEqualTo(6);
            assertThat(l.defaites()).isZero();
        });

        // 6e journée Dames : NCA gagne par forfait de GSPM, FBA-ABC reporté.
        List<MatchDto> dames6 = lire("/competitions/n1-dames-2026-2027/matchs?journee=6", new TypeReference<>() {
        });
        assertThat(dames6).anySatisfy(m -> {
            assertThat(m.domicile().nomCourt()).isEqualTo("NCA");
            assertThat(m.statut()).isEqualTo("FORFAIT");
            assertThat(m.scoreDomicile()).isEqualTo(20);
            assertThat(m.forfaitEquipeId()).isEqualTo(m.exterieur().id());
        }).anySatisfy(m -> {
            assertThat(m.domicile().nomCourt()).isEqualTo("FBA");
            assertThat(m.exterieur().nomCourt()).isEqualTo("ABC");
            assertThat(m.statut()).isEqualTo("REPORTE");
        });
        ClassementDto dames = lire("/competitions/n1-dames-2026-2027/classement", ClassementDto.class);
        assertThat(dames.groupes().get(0).lignes()).extracting(l -> l.equipe().nomCourt())
                .startsWith("SOA").endsWith("GSPM");
        CompetitionDto competition = lire("/competitions/n1-dames-2026-2027", CompetitionDto.class);
        assertThat(competition.resume().competition().journeesPrevues()).as("aller-retour-aller").isEqualTo(21);
        assertThat(competition.resume().matchsTotal()).isEqualTo(84);
        assertThat(competition.resume().competition().note()).contains("Scores réels");
    }

    @Test
    void les_ligues_d_or_et_d_argent_suivent_le_programme_officiel() throws Exception {
        CompetitionDto or = lire("/competitions/" + N1_HOMMES, CompetitionDto.class);
        assertThat(or.resume().competition().journeesPrevues()).isEqualTo(22);
        assertThat(or.resume().matchsTotal()).isEqualTo(132);
        assertThat(affiches(N1_HOMMES, 7)).contains("FUSION-ASA", "SOA-WARRIORS");
        // Coquille du PDF corrigée (« SOA - ABC ») ; match réel joué en sens inverse du programme : il garde son sens.
        assertThat(affiches(N1_HOMMES, 10)).contains("SOA-ASA", "WARRIORS-ABC");
        assertThat(affiches(N1_HOMMES, 3)).contains("JCA-SOA");
        assertThat(affiches(N1_HOMMES, 14)).contains("JCA-SOA");
        assertThat(affiches("n1-dames-2026-2027", 15)).containsExactlyInAnyOrder("ABC-SOA", "DIGITAL-NCA", "FBA-GSPM",
                "INJS-CSA T");

        // Ligue d'Argent : poule unique en aller simple.
        CompetitionDto argentHommes = lire("/competitions/n2-hommes-2026-2027", CompetitionDto.class);
        assertThat(argentHommes.resume().competition().journeesPrevues()).isEqualTo(15);
        assertThat(argentHommes.resume().matchsTotal()).isEqualTo(120);
        assertThat(affiches("n2-hommes-2026-2027", 3)).contains("RBB-RISING STARS", "BAT-BKC");
        CompetitionDto argentDames = lire("/competitions/n2-dames-2026-2027", CompetitionDto.class);
        assertThat(argentDames.resume().competition().journeesPrevues()).isEqualTo(11);
        assertThat(argentDames.resume().matchsTotal()).isEqualTo(66);
        assertThat(argentDames.resume().competition().note()).contains("programme officiel");
        assertThat(affiches("n2-dames-2026-2027", 1)).contains("INDENIE-U16/17", "DC ARROW-NBA");
    }

    private List<String> affiches(String competition, int journee) throws Exception {
        List<MatchDto> matchs = lire("/competitions/" + competition + "/matchs?journee=" + journee,
                new TypeReference<>() {
                });
        return matchs.stream().map(m -> m.domicile().nomCourt() + "-" + m.exterieur().nomCourt()).toList();
    }

    @Test
    void la_ligue_de_bronze_reprend_les_resultats_publies_par_la_fibb() throws Exception {
        String hommes = "n3-hommes-2026-2027";
        List<MatchDto> journee4 = lire("/competitions/" + hommes + "/matchs?journee=4", new TypeReference<>() {
        });
        assertThat(journee4).hasSize(8).anySatisfy(m -> {
            assertThat(m.domicile().nomCourt()).isEqualTo("OBCA");
            assertThat(m.exterieur().nomCourt()).isEqualTo("YOP 4 PANIERS");
            assertThat(m.scoreDomicile()).isEqualTo(54);
            assertThat(m.scoreExterieur()).isEqualTo(51);
        });
        // Youngsonics-OBCA (2e journée) n'a pas eu lieu : les deux équipes ont un match de moins.
        List<MatchDto> journee2 = lire("/competitions/" + hommes + "/matchs?journee=2", new TypeReference<>() {
        });
        assertThat(journee2).anySatisfy(m -> {
            assertThat(m.domicile().nomCourt()).isEqualTo("YOUNGSONICS");
            assertThat(m.statut()).isEqualTo("REPORTE");
        });
        ClassementDto classement = lire("/competitions/" + hommes + "/classement", ClassementDto.class);
        assertThat(classement.groupes().get(0).lignes()).anySatisfy(l -> {
            assertThat(l.equipe().nomCourt()).isEqualTo("ASEA");
            assertThat(l.joues()).isEqualTo(4);
            assertThat(l.victoires()).isEqualTo(4);
            assertThat(l.pointsMarques()).isEqualTo(274);
            assertThat(l.pointsEncaisses()).isEqualTo(219);
        }).anySatisfy(l -> {
            assertThat(l.equipe().nomCourt()).isEqualTo("OBCA");
            assertThat(l.joues()).isEqualTo(3);
        });
        List<MatchDto> journee5 = lire("/competitions/" + hommes + "/matchs?journee=5", new TypeReference<>() {
        });
        assertThat(journee5).hasSize(8).allSatisfy(m -> {
            assertThat(m.statut()).isEqualTo("PROGRAMME");
            assertThat(m.dateHeure().toLocalDate()).isEqualTo(java.time.LocalDate.of(2026, 12, 20));
        });

        // 3e journée Dames : BBC T gagne par forfait de Beach Basket.
        List<MatchDto> dames3 = lire("/competitions/n3-dames-2026-2027/matchs?journee=3", new TypeReference<>() {
        });
        assertThat(dames3).anySatisfy(m -> {
            assertThat(m.domicile().nomCourt()).isEqualTo("BBC T");
            assertThat(m.statut()).isEqualTo("FORFAIT");
            assertThat(m.forfaitEquipeId()).isEqualTo(m.exterieur().id());
        }).anySatisfy(m -> {
            assertThat(m.domicile().nomCourt()).isEqualTo("ASEA");
            assertThat(m.scoreDomicile()).isEqualTo(53);
            assertThat(m.scoreExterieur()).isEqualTo(13);
        });
        CompetitionDto dames = lire("/competitions/n3-dames-2026-2027", CompetitionDto.class);
        assertThat(dames.resume().competition().note()).contains("1re journée");
    }

    @Test
    void hors_ligue_d_or_la_feuille_ne_donne_que_les_points() throws Exception {
        String bronze = "n3-hommes-2026-2027";
        CompetitionDto competition = lire("/competitions/" + bronze, CompetitionDto.class);
        assertThat(competition.resume().competition().feuillesDetaillees()).isFalse();
        assertThat(lire("/competitions/" + N1_HOMMES, CompetitionDto.class).resume().competition().feuillesDetaillees())
                .isTrue();

        // Leaders et records : les seuls points (pas d'évaluation, de rebonds ni d'adresse inventés).
        LeadersDto leaders = lire("/competitions/" + bronze + "/leaders", LeadersDto.class);
        assertThat(leaders.categories()).filteredOn(c -> !c.leaders().isEmpty())
                .extracting(c -> c.categorie().code()).containsExactly("POINTS");
        RecordsDto records = lire("/competitions/" + bronze + "/records", RecordsDto.class);
        assertThat(records.individuels()).filteredOn(r -> !r.performances().isEmpty())
                .extracting(r -> r.categorie().code()).containsExactly("POINTS");

        StatsJoueursDto stats = lire("/competitions/" + bronze + "/statistiques/joueurs", StatsJoueursDto.class);
        assertThat(stats.joueurs()).isNotEmpty().allSatisfy(j -> {
            assertThat(j.totaux().matchsDetailles()).isZero();
            assertThat(j.totaux().matchs()).isPositive();
        });

        // Meilleurs de la journée : les meilleurs marqueurs ; feuille du match : les points de chaque joueur.
        VueJourneeDto journee = lire("/competitions/" + bronze + "/journees/4", VueJourneeDto.class);
        assertThat(journee.meilleurs()).isNotEmpty()
                .allSatisfy(p -> assertThat(p.categorie().code()).isEqualTo("POINTS"));
        MatchDto match = journee.matchs().get(0);
        FicheMatchDto fiche = lire("/matchs/" + match.id(), FicheMatchDto.class);
        assertThat(fiche.domicile().joueurs()).isNotEmpty().allSatisfy(l -> {
            assertThat(l.detaillee()).isFalse();
            assertThat(l.evaluation()).isZero();
        });
        assertThat(fiche.domicile().joueurs().stream().mapToInt(LigneStatDto::points).sum())
                .isEqualTo(match.scoreDomicile());
    }

    @Test
    void les_statistiques_sont_recalculees_a_partir_des_feuilles_de_match() throws Exception {
        StatsJoueursDto stats = lire("/competitions/" + N1_HOMMES + "/statistiques/joueurs", StatsJoueursDto.class);
        List<MatchDto> matchs = lire("/competitions/" + N1_HOMMES + "/matchs", new TypeReference<>() {
        });

        int pointsDesJoueurs = stats.joueurs().stream().mapToInt(s -> s.totaux().points()).sum();
        int pointsDesScores = matchs.stream().filter(MatchDto::feuille)
                .mapToInt(m -> m.scoreDomicile() + m.scoreExterieur()).sum();
        assertThat(pointsDesJoueurs).isPositive().isEqualTo(pointsDesScores);

        assertThat(stats.joueurs()).allSatisfy(s -> {
            TotauxDto t = s.totaux();
            assertThat(t.points()).isEqualTo(2 * t.tirs2Reussis() + 3 * t.tirs3Reussis() + t.lfReussis());
            assertThat(t.rebonds()).isEqualTo(t.rebondsOffensifs() + t.rebondsDefensifs());
        });
        assertThat(stats.joueurs()).extracting(s -> s.moyennes().points())
                .isSortedAccordingTo((a, b) -> Double.compare(b, a));
    }

    @Test
    void les_leaders_sont_tries_et_respectent_le_seuil_de_matchs() throws Exception {
        LeadersDto leaders = lire("/competitions/" + N1_HOMMES + "/leaders?nombre=10", LeadersDto.class);
        CompetitionDto competition = lire("/competitions/" + N1_HOMMES, CompetitionDto.class);
        int journeesJouees = competition.resume().journeeCourante();

        assertThat(leaders.categories()).hasSizeGreaterThanOrEqualTo(10);
        for (LeadersCategorie c : leaders.categories()) {
            assertThat(c.leaders()).as(c.categorie().code()).isNotEmpty()
                    .extracting(LeaderDto::valeur).isSortedAccordingTo((a, b) -> Double.compare(b, a));
            // Éligibilité : au moins 40 % des matchs de l'équipe.
            assertThat(c.leaders()).allSatisfy(l ->
                    assertThat(l.matchs()).isGreaterThanOrEqualTo((int) Math.ceil(0.4 * journeesJouees) - 1));
        }
    }

    @Test
    void la_phase_finale_2022_2023_est_deduite_des_matchs() throws Exception {
        TableauDto tableau = lire("/competitions/n1-hommes-2022-2023/tableau", TableauDto.class);
        assertThat(tableau.tours()).extracting(TourDto::phase).contains("DEMI", "FINALE");
        assertThat(tableau.champion().slug()).isEqualTo("abc-hommes");
    }

    @Test
    void la_feuille_de_match_signale_les_incoherences_du_site_actuel() throws Exception {
        List<MatchDto> historiques = lire("/competitions/n1-hommes-2022-2023/matchs", new TypeReference<>() {
        });
        Set<String> codes = new HashSet<>();
        for (MatchDto m : historiques.stream().filter(MatchDto::feuille).toList()) {
            FicheMatchDto fiche = lire("/matchs/" + m.id(), FicheMatchDto.class);
            fiche.anomalies().forEach(a -> codes.add(a.code()));
        }
        assertThat(codes).contains("POINTS_INCOHERENTS");

        // Les feuilles de la saison de démonstration sont cohérentes : publiables.
        List<MatchDto> demo = lire("/competitions/" + N1_HOMMES + "/matchs?journee=1", new TypeReference<>() {
        });
        for (MatchDto m : demo) {
            FicheMatchDto fiche = lire("/matchs/" + m.id(), FicheMatchDto.class);
            assertThat(fiche.anomalies()).noneMatch(a -> a.gravite().equals("ERREUR"));
            assertThat(fiche.domicile().totaux().points()).isEqualTo(m.scoreDomicile());
            assertThat(fiche.exterieur().totaux().points()).isEqualTo(m.scoreExterieur());
        }
    }

    @Test
    void fiche_equipe_puis_fiche_joueur() throws Exception {
        FicheEquipeDto equipe = lire("/equipes/abc-hommes", FicheEquipeDto.class);
        assertThat(equipe.equipe().nomClub()).isEqualTo("Abidjan Basketball Club");
        assertThat(equipe.competition().id()).isEqualTo(N1_HOMMES);
        assertThat(equipe.classement()).isNotNull();
        assertThat(equipe.effectif()).isNotEmpty();
        assertThat(equipe.calendrier()).isNotEmpty();

        String slug = equipe.effectif().get(0).joueur().slug();
        FicheJoueurDto joueur = lire("/joueurs/" + slug, FicheJoueurDto.class);
        assertThat(joueur.joueur().demo()).as("joueurs de la saison 2026-2027 : fictifs").isTrue();
        assertThat(joueur.equipeActuelle().slug()).isEqualTo("abc-hommes");
        assertThat(joueur.saisons()).isNotEmpty();
    }

    @Test
    void accueil() throws Exception {
        AccueilDto accueil = lire("/accueil", AccueilDto.class);
        assertThat(accueil.saison().id()).isEqualTo("2026-2027");
        assertThat(accueil.resultats()).isNotEmpty().allMatch(m -> m.scoreDomicile() != null);
        assertThat(accueil.aVenir()).isNotEmpty().allMatch(m -> m.statut().equals("PROGRAMME"));
        assertThat(accueil.classements()).isNotEmpty();
        assertThat(accueil.chiffres().matchsJoues()).isPositive();
    }

    @Test
    void les_erreurs_ont_un_format_commun() throws Exception {
        assertThat(erreur("/competitions/inconnue", 404).code()).isEqualTo("INTROUVABLE");
        assertThat(erreur("/competitions/" + N1_HOMMES + "/statistiques/joueurs?tri=XYZ", 400).code())
                .isEqualTo("REQUETE_INVALIDE");
        assertThat(erreur("/matchs?du=2026-01-01&au=2026-12-31", 400).code()).isEqualTo("PERIODE_INVALIDE");
        assertThat(erreur("/rien-ici", 404).code()).isEqualTo("INTROUVABLE");
    }

    private <T> T lire(String url, Class<T> type) throws Exception {
        return json.readValue(corps(url, 200), type);
    }

    private <T> T lire(String url, TypeReference<T> type) throws Exception {
        return json.readValue(corps(url, 200), type);
    }

    private ErreurApi erreur(String url, int statut) throws Exception {
        return json.readValue(corps(url, statut), ErreurApi.class);
    }

    private String corps(String url, int statut) throws Exception {
        return mvc.perform(get(API + url)).andExpect(status().is(statut)).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }
}
