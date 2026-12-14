package org.fibb.adapters.responses;

import org.fibb.adapters.responses.Reponses.*;
import org.fibb.domain.models.competitions.Competition;
import org.fibb.domain.models.competitions.JoueurEngage;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.MembreStaff;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.contenus.Actualite;
import org.fibb.domain.models.contenus.Album;
import org.fibb.domain.models.contenus.Evenement;
import org.fibb.domain.models.referentiel.Equipe;
import org.fibb.domain.models.referentiel.Joueur;
import org.fibb.domain.models.referentiel.Saison;
import org.fibb.domain.models.stats.Anomalie;
import org.fibb.domain.models.stats.CategorieStat;
import org.fibb.domain.models.stats.Leader;
import org.fibb.domain.models.stats.LigneClassement;
import org.fibb.domain.models.stats.Performance;
import org.fibb.domain.models.stats.StatsEquipe;
import org.fibb.domain.models.stats.StatsJoueur;
import org.fibb.domain.models.stats.TableauFinal;
import org.fibb.domain.models.stats.Totaux;
import org.fibb.domain.models.vues.Vues;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Passage des vues du domaine aux réponses JSON. Une instance porte les références (équipes, joueurs,
 * compétitions) de la vue en cours de conversion.
 */
public final class Convertisseur {

    private static final Map<String, String> RECORDS_COLLECTIFS = Map.of(
            "PLUS_GROS_SCORE", "Plus gros score d'une équipe",
            "PLUS_LARGE_VICTOIRE", "Plus large victoire",
            "MATCH_LE_PLUS_PROLIFIQUE", "Match le plus prolifique");
    private static final List<String> ORDRE_RECORDS_COLLECTIFS =
            List.of("PLUS_GROS_SCORE", "PLUS_LARGE_VICTOIRE", "MATCH_LE_PLUS_PROLIFIQUE");

    private final Vues.Refs refs;

    public Convertisseur(Vues.Refs refs) {
        this.refs = refs == null ? Vues.Refs.vide() : refs;
    }

    // ---- Références -------------------------------------------------------------------------------------------

    public static EquipeRef equipe(Equipe e) {
        return e == null ? null
                : new EquipeRef(e.id(), e.nom(), e.nomCourt(), e.nomClub(), e.slug(), e.logo(), e.ville(), e.demo());
    }

    public static JoueurRef joueur(Joueur j) {
        return j == null ? null : new JoueurRef(j.id(), j.nomComplet(), j.slug(), j.photo(), j.poste(), j.demo());
    }

    public static CompetitionRef competition(Competition c) {
        return c == null ? null
                : new CompetitionRef(c.id(), c.nom(), c.saisonId(), c.division().name(), c.division().libelle(),
                c.genre().name(), c.genre().libelle(), c.journeesPrevues(), c.qualifiesPlayoffs(), c.demo(),
                c.note(), c.feuillesDetaillees());
    }

    public static SaisonDto saison(Saison s) {
        return s == null ? null : new SaisonDto(s.id(), s.libelle(), s.debut(), s.fin(), s.courante());
    }

    public static CategorieDto categorie(CategorieStat c) {
        return new CategorieDto(c.name(), c.libelle(), c.unite(), c.pourcentage());
    }

    public EquipeRef equipe(Long id) {
        if (id == null) {
            return null;
        }
        Equipe e = refs.equipes().get(id);
        return e != null ? equipe(e) : new EquipeRef(id, "Équipe " + id, null, null, String.valueOf(id), null, null, false);
    }

    public JoueurRef joueur(Long id) {
        if (id == null) {
            return null;
        }
        Joueur j = refs.joueurs().get(id);
        return j != null ? joueur(j) : new JoueurRef(id, "Joueur " + id, String.valueOf(id), null, null, false);
    }

    public CompetitionRef competition(String id) {
        return id == null ? null : competition(refs.competitions().get(id));
    }

    // ---- Matchs -----------------------------------------------------------------------------------------------

    public MatchDto match(Match m) {
        Competition c = refs.competitions().get(m.competitionId());
        int reguliers = 4;
        List<PeriodeDto> periodes = m.periodes() == null ? List.of() : m.periodes().stream()
                .sorted(Comparator.comparingInt(Periode::numero))
                .map(p -> new PeriodeDto(p.numero(), p.numero() <= reguliers ? "Q" + p.numero()
                        : "P" + (p.numero() - reguliers), p.domicile(), p.exterieur()))
                .toList();
        return new MatchDto(m.id(), m.competitionId(), c == null ? null : c.nom(), m.phase().name(),
                m.phase().libelle(), m.journee(), m.libellePhase(), m.dateHeure(), m.salle(), equipe(m.domicileId()),
                equipe(m.exterieurId()), m.statut().name(), m.scoreDomicile(), m.scoreExterieur(), m.vainqueurId(),
                m.forfaitEquipeId(), periodes, m.prolongations(), m.feuille(), m.demo());
    }

    public List<MatchDto> matchs(List<Match> matchs) {
        return matchs.stream().map(this::match).toList();
    }

    // ---- Compétitions -----------------------------------------------------------------------------------------

    public ResumeCompetitionDto resume(Vues.ResumeCompetition r) {
        return new ResumeCompetitionDto(competition(r.competition()), r.equipes(), r.matchsJoues(), r.matchsTotal(),
                r.journeeCourante(), equipe(r.championId()));
    }

    public CompetitionDto competition(Vues.VueCompetition v) {
        return new CompetitionDto(resume(v.resume()),
                v.participations().stream().map(p -> new EquipeEngagee(equipe(p.equipeId()), p.groupe())).toList(),
                v.journees().stream().map(j -> new JourneeDto(j.numero(), j.debut(), j.fin(), j.joues(), j.total()))
                        .toList());
    }

    public LigneClassementDto ligne(LigneClassement l, Integer qualifies) {
        return new LigneClassementDto(l.rang(), equipe(l.equipeId()), l.joues(), l.victoires(), l.defaites(),
                l.forfaits(), l.pointsMarques(), l.pointsEncaisses(), l.difference(), l.points(),
                l.pourcentageVictoires(), l.moyennePour(), l.moyenneContre(), l.forme(), l.serie(),
                l.victoiresDomicile() + "-" + l.defaitesDomicile(),
                l.victoiresExterieur() + "-" + l.defaitesExterieur(), l.evolution(),
                qualifies != null && qualifies > 0 && l.rang() <= qualifies);
    }

    public ClassementDto classement(Vues.VueClassement v) {
        List<GroupeClassement> groupes = v.classements().entrySet().stream()
                .map(e -> new GroupeClassement(e.getKey(),
                        e.getValue().stream().map(l -> ligne(l, v.qualifies())).toList()))
                .toList();
        return new ClassementDto(competition(v.competition()), v.qualifies(), groupes);
    }

    // ---- Statistiques -----------------------------------------------------------------------------------------

    public static TotauxDto totaux(Totaux t) {
        return new TotauxDto(t.matchs(), t.matchsDetailles(), t.titularisations(), t.minutes(), t.points(), t.tirsReussis(),
                t.tirsTentes(), t.tirs2Reussis(), t.tirs2Tentes(), t.tirs3Reussis(), t.tirs3Tentes(), t.lfReussis(),
                t.lfTentes(), t.rebondsOffensifs(), t.rebondsDefensifs(), t.rebonds(), t.passes(),
                t.ballesPerdues(), t.interceptions(), t.contres(), t.fautes(), t.fautesProvoquees(), t.plusMoins(),
                t.evaluation(), t.doubleDoubles(), t.tripleDoubles(), t.pctTirs(), t.pct2(), t.pct3(), t.pctLf(),
                t.pctEffectif(), t.pctReel());
    }

    /** Moyennes par match : les points sur tous les matchs, le reste sur les seules feuilles complètes. */
    public static MoyennesDto moyennes(Totaux t) {
        return new MoyennesDto(t.parMatchDetaille(t.minutes()), t.parMatch(t.points()), t.parMatchDetaille(t.rebonds()),
                t.parMatchDetaille(t.rebondsOffensifs()), t.parMatchDetaille(t.passes()),
                t.parMatchDetaille(t.interceptions()), t.parMatchDetaille(t.contres()),
                t.parMatchDetaille(t.ballesPerdues()), t.parMatchDetaille(t.fautes()),
                t.parMatchDetaille(t.tirs3Reussis()), t.parMatchDetaille(t.evaluation()));
    }

    public StatsJoueurDto stats(StatsJoueur s, Map<Long, Integer> numeros) {
        return new StatsJoueurDto(joueur(s.joueurId()), equipe(s.equipeId()),
                numeros == null ? null : numeros.get(s.joueurId()), totaux(s.totaux()), moyennes(s.totaux()));
    }

    public StatsJoueursDto statsJoueurs(Vues.VueStatsJoueurs v, CategorieStat tri) {
        return new StatsJoueursDto(competition(v.competition()), tri == null ? null : tri.name(),
                v.stats().stream().map(s -> stats(s, v.numeros())).toList());
    }

    public StatsEquipeDto stats(StatsEquipe s) {
        return s == null ? null
                : new StatsEquipeDto(equipe(s.equipeId()), s.joues(), s.victoires(), s.pointsMarques(),
                s.pointsEncaisses(), s.pointsParMatch(), s.pointsEncaissesParMatch(), s.feuilles(),
                totaux(s.attaque()), moyennes(s.attaque()), totaux(s.defense()));
    }

    public StatsEquipesDto statsEquipes(Vues.VueStatsEquipes v) {
        return new StatsEquipesDto(competition(v.competition()), v.stats().stream().map(this::stats).toList());
    }

    public LeaderDto leader(Leader l) {
        return new LeaderDto(l.rang(), joueur(l.joueurId()), equipe(l.equipeId()), l.valeur(), l.matchs());
    }

    public LeadersDto leaders(Vues.VueLeaders v) {
        return new LeadersDto(competition(v.competition()), v.leaders().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new LeadersCategorie(categorie(e.getKey()), e.getValue().stream().map(this::leader).toList()))
                .toList());
    }

    public PerformanceDto performance(Performance p) {
        return p == null ? null
                : new PerformanceDto(categorie(p.categorie()), p.valeur(), p.matchId(), joueur(p.joueurId()),
                equipe(p.equipeId()), equipe(p.adversaireId()), p.date());
    }

    public RecordsDto records(Vues.VueRecords v) {
        List<RecordsCategorie> individuels = v.individuels().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new RecordsCategorie(categorie(e.getKey()),
                        e.getValue().stream().map(this::performance).toList()))
                .toList();
        List<RecordCollectif> collectifs = ORDRE_RECORDS_COLLECTIFS.stream()
                .filter(v.collectifs()::containsKey)
                .map(code -> new RecordCollectif(code, RECORDS_COLLECTIFS.get(code),
                        performance(v.collectifs().get(code))))
                .toList();
        return new RecordsDto(competition(v.competition()), individuels, collectifs);
    }

    public VueJourneeDto journee(Vues.VueJournee v) {
        return new VueJourneeDto(competition(v.competition()), v.numero(), matchs(v.matchs()),
                v.meilleurs().stream().map(this::performance).toList());
    }

    public TableauDto tableau(Vues.VueTableau v) {
        List<TourDto> tours = v.tours().stream()
                .map(t -> new TourDto(t.phase().name(), t.phase().libelle(), t.series().stream().map(this::serie).toList()))
                .toList();
        return new TableauDto(competition(v.competition()), tours, equipe(v.championId()));
    }

    private SerieDto serie(TableauFinal.Serie s) {
        return new SerieDto(equipe(s.equipeA()), equipe(s.equipeB()), s.victoiresA(), s.victoiresB(), s.matchs(),
                equipe(s.vainqueur()), s.terminee());
    }

    // ---- Fiche de match ---------------------------------------------------------------------------------------

    public LigneStatDto ligne(LigneStat l, Map<Long, Integer> numeros) {
        return new LigneStatDto(joueur(l.joueurId()), numeros == null ? null : numeros.get(l.joueurId()),
                l.titulaire(), l.minutes(), l.points(), l.tirs2Reussis(), l.tirs2Tentes(), l.tirs3Reussis(),
                l.tirs3Tentes(), l.lfReussis(), l.lfTentes(), l.rebondsOffensifs(), l.rebondsDefensifs(),
                l.rebonds(), l.passes(), l.ballesPerdues(), l.interceptions(), l.contres(), l.fautes(),
                l.fautesProvoquees(), l.plusMoins(), l.evaluation(), l.detaillee());
    }

    public FicheMatchDto ficheMatch(Vues.FicheMatch f) {
        Match m = f.match();
        return new FicheMatchDto(match(m), competition(m.competitionId()),
                feuille(m.domicileId(), f.lignes(), f.numeros()), feuille(m.exterieurId(), f.lignes(), f.numeros()),
                f.anomalies().stream().map(this::anomalie).toList(), matchs(f.confrontations()));
    }

    private FeuilleEquipe feuille(Long equipeId, List<LigneStat> lignes, Map<Long, Integer> numeros) {
        List<LigneStat> siennes = lignes.stream().filter(l -> Objects.equals(l.equipeId(), equipeId)).toList();
        return new FeuilleEquipe(equipe(equipeId), siennes.stream().map(l -> ligne(l, numeros)).toList(),
                siennes.isEmpty() ? null : totaux(Totaux.de(siennes).commeUnMatch()));
    }

    public AnomalieDto anomalie(Anomalie a) {
        return new AnomalieDto(a.gravite().name(), a.code(), a.message(), equipe(a.equipeId()),
                joueur(a.joueurId()));
    }

    // ---- Équipes et joueurs -----------------------------------------------------------------------------------

    public FicheEquipeDto ficheEquipe(Vues.FicheEquipe f) {
        Equipe e = f.equipe();
        Integer qualifies = f.competition() == null ? null : f.competition().qualifiesPlayoffs();
        Map<Long, Integer> numeros = new java.util.HashMap<>();
        f.effectif().forEach(j -> {
            if (j.numero() != null) {
                numeros.put(j.joueurId(), j.numero());
            }
        });
        return new FicheEquipeDto(equipe(e), e.nomClub(), e.genre().name(),
                f.competitions().stream().map(Convertisseur::competition).toList(), competition(f.competition()),
                f.classement() == null ? null : ligne(f.classement(), qualifies),
                f.effectif().stream().map(this::joueurEffectif).toList(),
                f.statsJoueurs().stream().map(s -> stats(s, numeros)).toList(),
                f.staff().stream().map(Convertisseur::staff).toList(), matchs(f.calendrier()), stats(f.stats()));
    }

    private JoueurEffectif joueurEffectif(JoueurEngage j) {
        Joueur joueur = refs.joueurs().get(j.joueurId());
        return new JoueurEffectif(joueur(j.joueurId()), j.numero(), joueur == null ? null : joueur.age(),
                joueur == null ? null : joueur.tailleCm(), joueur == null ? null : joueur.nationalite());
    }

    private static StaffDto staff(MembreStaff s) {
        return new StaffDto(s.nom(), s.fonction(), s.type().name());
    }

    public FicheJoueurDto ficheJoueur(Vues.FicheJoueur f) {
        Joueur j = f.joueur();
        JoueurDetail detail = new JoueurDetail(j.id(), j.nomComplet(), j.slug(), j.genre() == null ? null
                : j.genre().name(), j.dateNaissance(), j.age(), j.tailleCm(), j.poste(), j.nationalite(), j.photo(),
                j.demo());
        List<SaisonJoueurDto> saisons = f.saisons().stream()
                .map(s -> new SaisonJoueurDto(competition(s.competition()), equipe(s.equipeId()), s.numero(),
                        s.stats() == null ? null : totaux(s.stats().totaux()),
                        s.stats() == null ? null : moyennes(s.stats().totaux())))
                .toList();
        List<MatchJoueurDto> journal = f.journal().stream()
                .map(l -> journal(l, f.matchs().get(l.matchId())))
                .filter(Objects::nonNull)
                .toList();
        List<PerformanceDto> perfs = f.meilleuresPerfs().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> performance(e.getValue()))
                .toList();
        return new FicheJoueurDto(detail, equipe(f.equipeActuelleId()), saisons, journal, perfs);
    }

    private MatchJoueurDto journal(LigneStat l, Match m) {
        if (m == null) {
            return null;
        }
        Long equipe = l.equipeId();
        boolean domicile = m.domicile(equipe);
        Integer pour = domicile ? m.scoreDomicile() : m.scoreExterieur();
        Integer contre = domicile ? m.scoreExterieur() : m.scoreDomicile();
        String resultat = !m.joue() ? null : m.gagnePar(equipe) ? "V" : "D";
        return new MatchJoueurDto(m.id(), m.dateHeure(), m.competitionId(), equipe(equipe),
                equipe(m.adversaire(equipe)), domicile, resultat, pour, contre, ligne(l, null));
    }

    // ---- Contenus ---------------------------------------------------------------------------------------------

    public static ActualiteResume actualite(Actualite a) {
        return new ActualiteResume(a.id(), a.slug(), a.titre(), a.chapo(), a.image(), a.publieLe(), a.etiquettes(),
                a.rubrique(), a.demo());
    }

    public static EvenementResume evenement(Evenement e) {
        return new EvenementResume(e.id(), e.slug(), e.titre(), e.type(), e.lieu(), e.ville(), e.debut(), e.fin(),
                e.resume(), e.image(), e.lien(), e.demo());
    }

    public static AlbumResume album(Album a) {
        return new AlbumResume(a.id(), a.slug(), a.titre(), a.description(), a.publieLe(), a.nombrePhotos(),
                a.couverture());
    }

    public static <T, R> PageDto<R> page(org.fibb.domain.models.commun.Page<T> p, java.util.function.Function<T, R> f) {
        return new PageDto<>(p.elements().stream().map(f).toList(), p.page(), p.taille(), p.total(), p.pages());
    }

    public RechercheDto recherche(Vues.Recherche r) {
        return new RechercheDto(r.joueurs().stream().map(Convertisseur::joueur).toList(),
                r.equipes().stream().map(Convertisseur::equipe).toList(),
                r.actualites().stream().map(Convertisseur::actualite).toList());
    }

    public AccueilDto accueil(Vues.VueAccueil v) {
        Vues.Chiffres c = v.chiffres();
        return new AccueilDto(saison(v.saison()), matchs(v.resultats()), matchs(v.aVenir()),
                v.classements().stream().map(k -> new Convertisseur(fusion(k.refs())).classement(k)).toList(),
                v.leaders().stream().map(l -> new Convertisseur(fusion(l.refs())).leaders(l)).toList(),
                v.actualites().stream().map(Convertisseur::actualite).toList(), v.videos(),
                v.evenements().stream().map(Convertisseur::evenement).toList(),
                v.competitions().stream().map(this::resume).toList(),
                c == null ? null : new ChiffresDto(c.clubs(), c.joueurs(), c.competitions(), c.matchsJoues(),
                        c.pointsMarques()));
    }

    /** Les sous-vues de l'accueil portent leurs propres références : on les complète par celles de l'accueil. */
    private Vues.Refs fusion(Vues.Refs autres) {
        if (autres == null) {
            return refs;
        }
        Map<Long, Equipe> equipes = new java.util.HashMap<>(refs.equipes());
        equipes.putAll(autres.equipes());
        Map<Long, Joueur> joueurs = new java.util.HashMap<>(refs.joueurs());
        joueurs.putAll(autres.joueurs());
        Map<String, Competition> competitions = new java.util.HashMap<>(refs.competitions());
        competitions.putAll(autres.competitions());
        return new Vues.Refs(equipes, joueurs, competitions);
    }
}
