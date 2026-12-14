package org.fibb.adapters;

import jakarta.servlet.http.Cookie;
import org.fibb.adapters.responses.ErreurApi;
import org.fibb.adapters.responses.ReponsesAdmin.*;
import org.fibb.adapters.responses.Reponses.ClassementDto;
import org.fibb.adapters.responses.Reponses.FicheMatchDto;
import org.fibb.adapters.responses.Reponses.GroupeClassement;
import org.fibb.adapters.responses.Reponses.LigneClassementDto;
import org.fibb.adapters.securite.LimiteConnexions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Back-office de bout en bout : session, jeton CSRF, rôles, tableau de bord du lundi (week-end du 5-6 décembre 2026,
 * horloge figée au 7), contrôles qui bloquent une faute de frappe, publication et recalcul du classement.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class AdminApiTest {

    private static final String API = "/api/v1";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private LimiteConnexions limite;

    /** Le navigateur passe par le relais de Next : Spring reçoit l'en-tête Origin du site. */
    @Value("${app.url-publique}")
    private String origineSite;
    @Value("${app.comptes-demo.admin.email}")
    private String emailAdmin;
    @Value("${app.comptes-demo.admin.mot-de-passe}")
    private String motDePasseAdmin;
    @Value("${app.comptes-demo.statisticien.email}")
    private String emailStatisticien;
    @Value("${app.comptes-demo.statisticien.mot-de-passe}")
    private String motDePasseStatisticien;

    @BeforeEach
    void nouvelleFenetreDeConnexions() {
        limite.vider();
    }

    @Test
    void trop_de_tentatives_bloquent_la_connexion_quelques_minutes() throws Exception {
        for (int i = 0; i < 10; i++) {
            assertThat(tenterConnexion(emailAdmin, "essai-" + i).getResponse().getStatus()).isEqualTo(401);
        }
        MvcResult bloque = tenterConnexion(emailAdmin, motDePasseAdmin);
        assertThat(erreur(bloque, 429).code()).isEqualTo("TROP_DE_TENTATIVES");
        assertThat(bloque.getResponse().getHeader("Retry-After")).isNotBlank();
    }

    @Test
    void le_back_office_exige_une_session_et_le_jeton_csrf() throws Exception {
        assertThat(erreur(mvc.perform(get(API + "/admin/semaine")).andReturn(), 401).code()).isEqualTo("NON_CONNECTE");
        assertThat(erreur(mvc.perform(get(API + "/auth/moi")).andReturn(), 401).code()).isEqualTo("NON_CONNECTE");

        MockHttpSession session = connecter(emailStatisticien, motDePasseStatisticien);
        MvcResult sansJeton = mvc.perform(put(API + "/admin/matchs/1/brouillon").session(session)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andReturn();
        assertThat(erreur(sansJeton, 403).code()).isEqualTo("JETON_CSRF_INVALIDE");

        CompteDto moi = lire(mvc.perform(get(API + "/auth/moi").session(session)).andReturn(), 200, CompteDto.class);
        assertThat(moi.role()).isEqualTo("STATISTICIEN");

        ecrire(post(API + "/auth/deconnexion"), session, null);
        assertThat(mvc.perform(get(API + "/admin/semaine").session(session)).andReturn().getResponse().getStatus())
                .isEqualTo(401);
    }

    @Test
    void une_autre_origine_que_le_site_ne_peut_pas_ecrire() throws Exception {
        Cookie jeton = jetonCsrf(null);
        MvcResult r = mvc.perform(post(API + "/auth/connexion").header("Origin", "https://exemple.org").cookie(jeton)
                .header("X-XSRF-TOKEN", jeton.getValue()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new ConnexionRequete(emailAdmin, motDePasseAdmin)))).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(403);
        assertThat(r.getRequest().getSession(false)).isNull();
    }

    @Test
    void une_connexion_refusee_ne_dit_pas_si_le_compte_existe() throws Exception {
        ErreurApi mauvaisMotDePasse = erreur(tenterConnexion(emailAdmin, "pas-le-bon"), 401);
        ErreurApi inconnu = erreur(tenterConnexion("personne@fibb.demo", "pas-le-bon"), 401);
        assertThat(mauvaisMotDePasse).isEqualTo(inconnu);
        assertThat(inconnu.code()).isEqualTo("IDENTIFIANTS_INVALIDES");
    }

    @Test
    void le_lundi_le_statisticien_corrige_le_brouillon_bloque_puis_publie() throws Exception {
        MockHttpSession session = connecter(emailStatisticien, motDePasseStatisticien);
        SemaineDto semaine = lire(mvc.perform(get(API + "/admin/semaine").session(session)).andReturn(), 200,
                SemaineDto.class);
        assertThat(semaine.debut()).hasToString("2026-12-07");
        assertThat(semaine.matchs()).extracting(LigneSemaineDto::etat)
                .contains("PUBLIE", "BROUILLON", "A_SAISIR");
        // Ligue d'Or, 6e journée : résultats publiés le soir même (un forfait compris), FBA-ABC Dames reporté.
        assertThat(semaine.matchs()).filteredOn(l -> l.match().competitionId().startsWith("n1-dames"))
                .extracting(LigneSemaineDto::etat).containsExactlyInAnyOrder("PUBLIE", "PUBLIE", "PUBLIE", "REPORTE");
        assertThat(semaine.matchs()).filteredOn(l -> l.match().competitionId().startsWith("n1-hommes"))
                .extracting(LigneSemaineDto::etat).containsOnly("PUBLIE").hasSize(6);

        // Le brouillon de N2 Hommes contient une faute de frappe : la publication est refusée.
        LigneSemaineDto bloque = semaine.matchs().stream().filter(l -> l.erreurs() > 0).findFirst().orElseThrow();
        assertThat(bloque.match().competitionId()).isEqualTo("n2-hommes-2026-2027");
        Long id = bloque.match().id();
        FeuilleSaisieDto feuille = lire(mvc.perform(get(API + "/admin/matchs/" + id + "/feuille").session(session))
                .andReturn(), 200, FeuilleSaisieDto.class);
        assertThat(feuille.source()).isEqualTo("BROUILLON");
        assertThat(feuille.anomalies()).extracting(a -> a.code()).contains("POINTS_INCOHERENTS");
        ErreurApi refus = erreur(ecrire(post(API + "/admin/matchs/" + id + "/publication"), session, feuille.saisie()), 422);
        assertThat(refus.code()).isEqualTo("FEUILLE_NON_PUBLIABLE");

        // Ligue d'Argent : feuille « points par joueur » (pas de FIBA LiveStats hors Ligue d'Or).
        assertThat(feuille.competition().feuillesDetaillees()).isFalse();
        assertThat(feuille.saisie().lignes()).allSatisfy(l -> assertThat(l.points()).isNotNull());
        // Correction : 4 points de trop pour le premier joueur de l'équipe qui reçoit.
        Long domicile = feuille.match().domicile().id();
        int points = feuille.saisie().lignes().stream().filter(l -> Objects.equals(l.equipeId(), domicile))
                .mapToInt(LigneSaisieDto::points).sum();
        assertThat(points - feuille.saisie().scoreDomicile()).isEqualTo(4);
        List<LigneSaisieDto> lignes = new ArrayList<>(feuille.saisie().lignes());
        LigneSaisieDto l = lignes.get(0);
        assertThat(l.equipeId()).isEqualTo(domicile);
        lignes.set(0, new LigneSaisieDto(l.equipeId(), l.joueurId(), null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, l.points() - 4));
        SaisieDto corrigee = new SaisieDto(feuille.saisie().statut(), feuille.saisie().scoreDomicile(),
                feuille.saisie().scoreExterieur(), null, feuille.saisie().periodes(), lignes);

        ResultatSaisieDto controle = lire(ecrire(post(API + "/admin/matchs/" + id + "/controle"), session, corrigee),
                200, ResultatSaisieDto.class);
        assertThat(controle.publiable()).isTrue();

        int joues = matchsAuClassement("n2-hommes-2026-2027");
        ResultatSaisieDto publie = lire(ecrire(post(API + "/admin/matchs/" + id + "/publication"), session, corrigee),
                200, ResultatSaisieDto.class);
        assertThat(publie.publiee()).isTrue();
        assertThat(publie.match().statut()).isEqualTo("TERMINE");

        // Le site public voit aussitôt le résultat, la feuille et le classement recalculé.
        assertThat(matchsAuClassement("n2-hommes-2026-2027")).isEqualTo(joues + 2);
        FicheMatchDto fiche = lire(mvc.perform(get(API + "/matchs/" + id)).andReturn(), 200, FicheMatchDto.class);
        assertThat(fiche.domicile().totaux().points()).isEqualTo(corrigee.scoreDomicile());
        assertThat(fiche.domicile().joueurs()).allSatisfy(j -> assertThat(j.detaillee()).isFalse());
        assertThat(fiche.anomalies()).noneMatch(a -> a.gravite().equals("ERREUR"));

        List<EntreeJournalDto> journal = lire(mvc.perform(get(API + "/admin/journal").session(session)).andReturn(),
                200, new TypeReference<>() {
                });
        assertThat(journal).anySatisfy(e -> {
            assertThat(e.action()).isEqualTo("PUBLICATION");
            assertThat(e.matchId()).isEqualTo(id);
            assertThat(e.auteur()).isEqualTo("Statisticien (démo)");
        });
    }

    @Test
    void le_score_seul_suffit_a_mettre_le_classement_a_jour() throws Exception {
        MockHttpSession session = connecter(emailStatisticien, motDePasseStatisticien);
        LigneSemaineDto aSaisir = semaine(session, null).matchs().stream()
                .filter(l -> l.etat().equals("A_SAISIR") && l.match().competitionId().startsWith("espoirs-dames"))
                .findFirst().orElseThrow();
        SaisieDto score = new SaisieDto("TERMINE", 61, 57, null, List.of(), List.of());
        ResultatSaisieDto r = lire(ecrire(post(API + "/admin/matchs/" + aSaisir.match().id() + "/publication"), session,
                score), 200, ResultatSaisieDto.class);
        assertThat(r.anomalies()).extracting(a -> a.code()).contains("STATISTIQUES_NON_SAISIES");
        FicheMatchDto fiche = lire(mvc.perform(get(API + "/matchs/" + aSaisir.match().id())).andReturn(), 200,
                FicheMatchDto.class);
        assertThat(fiche.match().statut()).isEqualTo("TERMINE");
        assertThat(fiche.match().scoreDomicile()).isEqualTo(61);
        assertThat(fiche.match().feuille()).isFalse();
    }

    @Test
    void seul_un_administrateur_corrige_une_feuille_publiee() throws Exception {
        MockHttpSession statisticien = connecter(emailStatisticien, motDePasseStatisticien);
        LigneSemaineDto publie = semaine(statisticien, null).matchs().stream()
                .filter(l -> l.etat().equals("PUBLIE") && l.match().competitionId().startsWith("n1-hommes"))
                .findFirst().orElseThrow();
        String url = API + "/admin/matchs/" + publie.match().id();
        FeuilleSaisieDto feuille = lire(mvc.perform(get(url + "/feuille").session(statisticien)).andReturn(), 200,
                FeuilleSaisieDto.class);
        assertThat(feuille.source()).isEqualTo("PUBLIEE");
        assertThat(erreur(ecrire(put(url + "/brouillon"), statisticien, feuille.saisie()), 403).code())
                .isEqualTo("ACCES_REFUSE");

        MockHttpSession admin = connecter(emailAdmin, motDePasseAdmin);
        lire(ecrire(put(url + "/brouillon"), admin, feuille.saisie()), 200, ResultatSaisieDto.class);
        assertThat(ecrire(delete(url + "/brouillon"), admin, null).getResponse().getStatus()).isEqualTo(204);
    }

    @Test
    void un_joueur_hors_effectif_est_refuse() throws Exception {
        MockHttpSession session = connecter(emailStatisticien, motDePasseStatisticien);
        LigneSemaineDto aSaisir = semaine(session, null).matchs().stream()
                .filter(l -> l.etat().equals("A_SAISIR") && l.match().competitionId().startsWith("n4-hommes"))
                .findFirst().orElseThrow();
        String url = API + "/admin/matchs/" + aSaisir.match().id();
        FeuilleSaisieDto feuille = lire(mvc.perform(get(url + "/feuille").session(session)).andReturn(), 200,
                FeuilleSaisieDto.class);
        assertThat(feuille.source()).isEqualTo("NOUVELLE");
        // Un joueur de l'équipe visiteuse inscrit pour l'équipe qui reçoit.
        Long intrus = feuille.exterieur().effectif().get(0).joueur().id();
        SaisieDto saisie = new SaisieDto("TERMINE", 70, 60, null, List.of(), List.of(new LigneSaisieDto(
                feuille.match().domicile().id(), intrus, true, 30, 5, 9, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, null,
                null)));
        assertThat(erreur(ecrire(put(url + "/brouillon"), session, saisie), 400).code()).isEqualTo("JOUEUR_HORS_EFFECTIF");
    }

    @Test
    void l_administrateur_gere_le_calendrier() throws Exception {
        MockHttpSession statisticien = connecter(emailStatisticien, motDePasseStatisticien);
        LigneSemaineDto aVenir = semaine(statisticien, "2026-12-19").matchs().stream()
                .filter(l -> l.etat().equals("A_VENIR") && l.match().competitionId().startsWith("n2-dames"))
                .findFirst().orElseThrow();
        String url = API + "/admin/matchs/" + aVenir.match().id();
        assertThat(erreur(ecrire(post(url + "/report"), statisticien, null), 403).code()).isEqualTo("ACCES_REFUSE");

        MockHttpSession admin = connecter(emailAdmin, motDePasseAdmin);
        assertThat(ecrire(post(url + "/report"), admin, null).getResponse().getStatus()).isEqualTo(204);
        assertThat(lire(mvc.perform(get(API + "/matchs/" + aVenir.match().id())).andReturn(), 200, FicheMatchDto.class)
                .match().statut()).isEqualTo("REPORTE");

        LocalDateTime nouvelle = LocalDateTime.of(2027, 1, 9, 18, 0);
        assertThat(ecrire(put(url + "/programmation"), admin, new ProgrammationRequete(nouvelle, null))
                .getResponse().getStatus()).isEqualTo(204);
        FicheMatchDto fiche = lire(mvc.perform(get(API + "/matchs/" + aVenir.match().id())).andReturn(), 200,
                FicheMatchDto.class);
        assertThat(fiche.match().statut()).isEqualTo("PROGRAMME");
        assertThat(fiche.match().dateHeure()).isEqualTo(nouvelle);
    }

    @Test
    void l_api_publique_garde_son_cache_et_pas_le_back_office() throws Exception {
        MvcResult publique = mvc.perform(get(API + "/saisons")).andReturn();
        assertThat(publique.getResponse().getHeader("ETag")).isNotBlank();
        assertThat(publique.getResponse().getHeader("Cache-Control")).isNull();

        MockHttpSession session = connecter(emailStatisticien, motDePasseStatisticien);
        MvcResult admin = mvc.perform(get(API + "/admin/semaine").session(session)).andReturn();
        assertThat(admin.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
    }

    // ---- Outils -------------------------------------------------------------------------------------------------

    private SemaineDto semaine(MockHttpSession session, String jour) throws Exception {
        return lire(mvc.perform(get(API + "/admin/semaine" + (jour == null ? "" : "?jour=" + jour)).session(session))
                .andReturn(), 200, SemaineDto.class);
    }

    private int matchsAuClassement(String competition) throws Exception {
        ClassementDto c = lire(mvc.perform(get(API + "/competitions/" + competition + "/classement")).andReturn(), 200,
                ClassementDto.class);
        return c.groupes().stream().map(GroupeClassement::lignes).flatMap(List::stream)
                .mapToInt(LigneClassementDto::joues).sum();
    }

    private Cookie jetonCsrf(MockHttpSession session) throws Exception {
        MockHttpServletRequestBuilder requete = get(API + "/auth/csrf");
        if (session != null) {
            requete.session(session);
        }
        Cookie jeton = mvc.perform(requete).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(jeton).isNotNull();
        return jeton;
    }

    private MvcResult tenterConnexion(String email, String motDePasse) throws Exception {
        Cookie jeton = jetonCsrf(null);
        return mvc.perform(post(API + "/auth/connexion").header("Origin", origineSite).cookie(jeton)
                .header("X-XSRF-TOKEN", jeton.getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new ConnexionRequete(email, motDePasse)))).andReturn();
    }

    private MockHttpSession connecter(String email, String motDePasse) throws Exception {
        MvcResult r = tenterConnexion(email, motDePasse);
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        return (MockHttpSession) r.getRequest().getSession(false);
    }

    private MvcResult ecrire(MockHttpServletRequestBuilder requete, MockHttpSession session, Object corps) throws Exception {
        Cookie jeton = jetonCsrf(session);
        requete.session(session).header("Origin", origineSite).cookie(jeton).header("X-XSRF-TOKEN", jeton.getValue());
        if (corps != null) {
            requete.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corps));
        }
        return mvc.perform(requete).andReturn();
    }

    private <T> T lire(MvcResult r, int statut, Class<T> type) throws Exception {
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo(statut);
        return json.readValue(r.getResponse().getContentAsString(StandardCharsets.UTF_8), type);
    }

    private <T> T lire(MvcResult r, int statut, TypeReference<T> type) throws Exception {
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo(statut);
        return json.readValue(r.getResponse().getContentAsString(StandardCharsets.UTF_8), type);
    }

    private ErreurApi erreur(MvcResult r, int statut) throws Exception {
        return lire(r, statut, ErreurApi.class);
    }
}
