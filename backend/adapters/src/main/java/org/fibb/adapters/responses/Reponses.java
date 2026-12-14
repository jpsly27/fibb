package org.fibb.adapters.responses;

import org.fibb.domain.models.contenus.Media;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Réponses JSON de l'API publique. Les équipes, joueurs et compétitions référencés sont résolus en petits objets
 * ({@link EquipeRef}, {@link JoueurRef}, {@link CompetitionRef}) : le frontend n'a jamais à refaire de requête
 * pour afficher un nom ou un logo.
 */
public final class Reponses {

    private Reponses() {
    }

    // ---- Références -------------------------------------------------------------------------------------------

    public record EquipeRef(Long id, String nom, String nomCourt, String nomClub, String slug, String logo, String ville,
                            boolean demo) {
    }

    public record JoueurRef(Long id, String nom, String slug, String photo, String poste, boolean demo) {
    }

    public record CompetitionRef(String id, String nom, String saisonId, String division, String divisionLibelle,
                                 String genre, String genreLibelle, Integer journeesPrevues, int qualifiesPlayoffs,
                                 boolean demo, String note, boolean feuillesDetaillees) {
    }

    public record SaisonDto(String id, String libelle, LocalDate debut, LocalDate fin, boolean courante) {
    }

    // ---- Matchs -----------------------------------------------------------------------------------------------

    public record PeriodeDto(int numero, String libelle, int domicile, int exterieur) {
    }

    public record MatchDto(Long id, String competitionId, String competitionNom, String phase, String phaseLibelle,
                           Integer journee, String libelle, LocalDateTime dateHeure, String salle, EquipeRef domicile,
                           EquipeRef exterieur, String statut, Integer scoreDomicile, Integer scoreExterieur,
                           Long vainqueurId, Long forfaitEquipeId, List<PeriodeDto> periodes, int prolongations,
                           boolean feuille, boolean demo) {
    }

    // ---- Compétitions -----------------------------------------------------------------------------------------

    public record ResumeCompetitionDto(CompetitionRef competition, int equipes, int matchsJoues, int matchsTotal,
                                       Integer journeeCourante, EquipeRef champion) {
    }

    public record JourneeDto(int numero, LocalDate debut, LocalDate fin, int joues, int total) {
    }

    public record EquipeEngagee(EquipeRef equipe, String groupe) {
    }

    public record CompetitionDto(ResumeCompetitionDto resume, List<EquipeEngagee> equipes, List<JourneeDto> journees) {
    }

    public record LigneClassementDto(int rang, EquipeRef equipe, int joues, int victoires, int defaites, int forfaits,
                                     int pointsMarques, int pointsEncaisses, int difference, int points,
                                     double pctVictoires, double moyennePour, double moyenneContre,
                                     List<String> forme, String serie, String bilanDomicile,
                                     String bilanExterieur, Integer evolution, boolean qualifie) {
    }

    public record GroupeClassement(String groupe, List<LigneClassementDto> lignes) {
    }

    public record ClassementDto(CompetitionRef competition, Integer qualifies, List<GroupeClassement> groupes) {
    }

    // ---- Statistiques -----------------------------------------------------------------------------------------

    public record CategorieDto(String code, String libelle, String unite, boolean pourcentage) {
    }

    /**
     * Cumuls bruts ; points et évaluation sont recalculés à partir des tirs, jamais saisis. {@code matchsDetailles} :
     * matchs à feuille complète, seuls à compter hors points (0 : seuls les points sont connus).
     */
    public record TotauxDto(int matchs, int matchsDetailles, int titularisations, int minutes, int points, int tirsReussis,
                            int tirsTentes, int tirs2Reussis, int tirs2Tentes, int tirs3Reussis, int tirs3Tentes,
                            int lfReussis, int lfTentes, int rebondsOffensifs, int rebondsDefensifs, int rebonds,
                            int passes, int ballesPerdues, int interceptions, int contres, int fautes,
                            int fautesProvoquees, int plusMoins, int evaluation, int doubleDoubles,
                            int tripleDoubles, Double pctTirs, Double pct2, Double pct3, Double pctLf,
                            Double pctEffectif, Double pctReel) {
    }

    public record MoyennesDto(double minutes, double points, double rebonds, double rebondsOffensifs, double passes,
                              double interceptions, double contres, double ballesPerdues, double fautes,
                              double tirs3Reussis, double evaluation) {
    }

    public record StatsJoueurDto(JoueurRef joueur, EquipeRef equipe, Integer numero, TotauxDto totaux,
                                 MoyennesDto moyennes) {
    }

    public record StatsJoueursDto(CompetitionRef competition, String tri, List<StatsJoueurDto> joueurs) {
    }

    public record StatsEquipeDto(EquipeRef equipe, int joues, int victoires, int pointsMarques, int pointsEncaisses,
                                 double pointsParMatch, double pointsEncaissesParMatch, int feuilles,
                                 TotauxDto attaque, MoyennesDto moyennes, TotauxDto defense) {
    }

    public record StatsEquipesDto(CompetitionRef competition, List<StatsEquipeDto> equipes) {
    }

    public record LeaderDto(int rang, JoueurRef joueur, EquipeRef equipe, double valeur, int matchs) {
    }

    public record LeadersCategorie(CategorieDto categorie, List<LeaderDto> leaders) {
    }

    public record LeadersDto(CompetitionRef competition, List<LeadersCategorie> categories) {
    }

    public record PerformanceDto(CategorieDto categorie, double valeur, Long matchId, JoueurRef joueur,
                                 EquipeRef equipe, EquipeRef adversaire, LocalDateTime date) {
    }

    public record RecordsCategorie(CategorieDto categorie, List<PerformanceDto> performances) {
    }

    public record RecordCollectif(String code, String libelle, PerformanceDto performance) {
    }

    public record RecordsDto(CompetitionRef competition, List<RecordsCategorie> individuels,
                             List<RecordCollectif> collectifs) {
    }

    public record VueJourneeDto(CompetitionRef competition, int numero, List<MatchDto> matchs,
                                List<PerformanceDto> meilleurs) {
    }

    public record SerieDto(EquipeRef equipeA, EquipeRef equipeB, int victoiresA, int victoiresB, List<Long> matchs,
                           EquipeRef vainqueur, boolean terminee) {
    }

    public record TourDto(String phase, String libelle, List<SerieDto> series) {
    }

    public record TableauDto(CompetitionRef competition, List<TourDto> tours, EquipeRef champion) {
    }

    // ---- Fiche de match ---------------------------------------------------------------------------------------

    public record LigneStatDto(JoueurRef joueur, Integer numero, boolean titulaire, int minutes, int points,
                               int tirs2Reussis, int tirs2Tentes, int tirs3Reussis, int tirs3Tentes, int lfReussis,
                               int lfTentes, int rebondsOffensifs, int rebondsDefensifs, int rebonds, int passes,
                               int ballesPerdues, int interceptions, int contres, int fautes, int fautesProvoquees,
                               Integer plusMoins, int evaluation, boolean detaillee) {
    }

    public record FeuilleEquipe(EquipeRef equipe, List<LigneStatDto> joueurs, TotauxDto totaux) {
    }

    public record AnomalieDto(String gravite, String code, String message, EquipeRef equipe, JoueurRef joueur) {
    }

    public record FicheMatchDto(MatchDto match, CompetitionRef competition, FeuilleEquipe domicile,
                                FeuilleEquipe exterieur, List<AnomalieDto> anomalies, List<MatchDto> confrontations) {
    }

    // ---- Équipes et joueurs -----------------------------------------------------------------------------------

    public record JoueurEffectif(JoueurRef joueur, Integer numero, Integer age, Integer tailleCm, String nationalite) {
    }

    public record StaffDto(String nom, String fonction, String type) {
    }

    public record FicheEquipeDto(EquipeRef equipe, String nomClub, String genre, List<CompetitionRef> competitions,
                                 CompetitionRef competition, LigneClassementDto classement,
                                 List<JoueurEffectif> effectif, List<StatsJoueurDto> statsJoueurs,
                                 List<StaffDto> staff, List<MatchDto> calendrier, StatsEquipeDto stats) {
    }

    public record JoueurDetail(Long id, String nom, String slug, String genre, LocalDate dateNaissance, Integer age,
                               Integer tailleCm, String poste, String nationalite, String photo, boolean demo) {
    }

    public record SaisonJoueurDto(CompetitionRef competition, EquipeRef equipe, Integer numero, TotauxDto totaux,
                                  MoyennesDto moyennes) {
    }

    /** Une ligne du journal de matchs d'un joueur. */
    public record MatchJoueurDto(Long matchId, LocalDateTime date, String competitionId, EquipeRef equipe,
                                 EquipeRef adversaire, boolean domicile, String resultat, Integer scorePour,
                                 Integer scoreContre, LigneStatDto stats) {
    }

    public record FicheJoueurDto(JoueurDetail joueur, EquipeRef equipeActuelle, List<SaisonJoueurDto> saisons,
                                 List<MatchJoueurDto> journal, List<PerformanceDto> meilleuresPerfs) {
    }

    // ---- Contenus ---------------------------------------------------------------------------------------------

    public record ActualiteResume(Long id, String slug, String titre, String chapo, Media image, Instant publieLe,
                                  List<String> etiquettes, String rubrique, boolean demo) {
    }

    public record EvenementResume(Long id, String slug, String titre, String type, String lieu, String ville,
                                  LocalDate debut, LocalDate fin, String resume, Media image, String lien,
                                  boolean demo) {
    }

    public record AlbumResume(Long id, String slug, String titre, String description, Instant publieLe,
                              int nombrePhotos, Media couverture) {
    }

    public record PageDto<T>(List<T> elements, int page, int taille, long total, int pages) {
    }

    public record RechercheDto(List<JoueurRef> joueurs, List<EquipeRef> equipes, List<ActualiteResume> actualites) {
    }

    public record ChiffresDto(long clubs, long joueurs, int competitions, int matchsJoues, int pointsMarques) {
    }

    public record AccueilDto(SaisonDto saison, List<MatchDto> resultats, List<MatchDto> aVenir,
                             List<ClassementDto> classements, List<LeadersDto> leaders,
                             List<ActualiteResume> actualites, List<org.fibb.domain.models.contenus.Video> videos,
                             List<EvenementResume> evenements, List<ResumeCompetitionDto> competitions,
                             ChiffresDto chiffres) {
    }
}
