package org.fibb.domain.services;

import org.fibb.domain.ddd.DomaineService;
import org.fibb.domain.exceptions.AccesRefuseException;
import org.fibb.domain.exceptions.DonneesInvalidesException;
import org.fibb.domain.exceptions.RegleMetierException;
import org.fibb.domain.exceptions.RessourceIntrouvableException;
import org.fibb.domain.models.competitions.Competition;
import org.fibb.domain.models.competitions.JoueurEngage;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.StatutMatch;
import org.fibb.domain.models.referentiel.Equipe;
import org.fibb.domain.models.referentiel.Saison;
import org.fibb.domain.models.saisie.Acteur;
import org.fibb.domain.models.saisie.ActionJournal;
import org.fibb.domain.models.saisie.Brouillon;
import org.fibb.domain.models.saisie.ControleSaisie;
import org.fibb.domain.models.saisie.EntreeJournal;
import org.fibb.domain.models.saisie.EtatSaisie;
import org.fibb.domain.models.saisie.SaisieFeuille;
import org.fibb.domain.models.saisie.VuesSaisie;
import org.fibb.domain.models.stats.Anomalie;
import org.fibb.domain.models.vues.Vues;
import org.fibb.domain.ports.driven.CompetitionRepo;
import org.fibb.domain.ports.driven.JournalRepo;
import org.fibb.domain.ports.driven.ReferentielRepo;
import org.fibb.domain.ports.driven.SaisieRepo;
import org.fibb.domain.ports.driver.SaisieResultats;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Back-office de saisie. Seuls le résultat, les périodes et la feuille de match sont écrits : classements, moyennes,
 * leaders et records du site se recalculent d'eux-mêmes à la lecture suivante.
 */
@DomaineService
public class SaisieService implements SaisieResultats {

    static final int HISTORIQUE_MATCH = 20;
    static final int JOURNAL_MAX = 200;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy 'à' HH'h'mm", Locale.FRENCH);
    private static final Comparator<Match> ORDRE = Comparator
            .comparing(Match::dateHeure, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Match::id);

    private final CompetitionRepo competitions;
    private final ReferentielRepo referentiel;
    private final SaisieRepo saisies;
    private final JournalRepo journal;
    private final Clock horloge;

    public SaisieService(CompetitionRepo competitions, ReferentielRepo referentiel, SaisieRepo saisies,
                         JournalRepo journal, Clock horloge) {
        this.competitions = competitions;
        this.referentiel = referentiel;
        this.saisies = saisies;
        this.journal = journal;
        this.horloge = horloge;
    }

    // ---- Tableau de bord ----------------------------------------------------------------------------------------

    @Override
    public VuesSaisie.VueSemaine semaine(LocalDate jour) {
        LocalDate lundi = jour.with(DayOfWeek.MONDAY);
        LocalDate dimanche = lundi.plusDays(6);
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        Saison saison = referentiel.saisonCourante()
                .orElseThrow(() -> new RessourceIntrouvableException("Saison courante", "-"));
        List<Competition> courantes = competitions.competitions(saison.id());
        Set<String> ids = courantes.stream().map(Competition::id).collect(Collectors.toSet());

        List<Match> semaine = competitions.matchsEntre(lundi.atStartOfDay(), dimanche.atTime(LocalTime.MAX)).stream()
                .filter(m -> ids.contains(m.competitionId()))
                .sorted(ORDRE).toList();
        List<Match> enRetard = lundi.isAfter(saison.debut())
                ? competitions.matchsEntre(saison.debut().atStartOfDay(), lundi.atStartOfDay().minusNanos(1)).stream()
                .filter(m -> ids.contains(m.competitionId()) && m.statut() == StatutMatch.PROGRAMME
                        && m.dateHeure() != null && m.dateHeure().isBefore(maintenant))
                .sorted(ORDRE).toList()
                : List.of();

        Map<Long, Brouillon> brouillons = saisies.brouillons(
                Stream.concat(semaine.stream(), enRetard.stream()).map(Match::id).toList());
        return new VuesSaisie.VueSemaine(lundi, dimanche, lignes(semaine, brouillons, maintenant),
                lignes(enRetard, brouillons, maintenant),
                refs(Stream.concat(semaine.stream(), enRetard.stream()).toList(), List.of(), courantes));
    }

    private List<VuesSaisie.LigneSemaine> lignes(List<Match> matchs, Map<Long, Brouillon> brouillons,
                                                 LocalDateTime maintenant) {
        List<VuesSaisie.LigneSemaine> lignes = new ArrayList<>();
        for (Match m : matchs) {
            Brouillon b = brouillons.get(m.id());
            int erreurs = 0;
            int alertes = 0;
            if (b != null) {
                for (Anomalie a : ControleSaisie.verifier(m, b.saisie(), maintenant)) {
                    if (a.gravite() == Anomalie.Gravite.ERREUR) {
                        erreurs++;
                    } else {
                        alertes++;
                    }
                }
            }
            lignes.add(new VuesSaisie.LigneSemaine(m, EtatSaisie.de(m, b != null, maintenant), b, erreurs, alertes));
        }
        return lignes;
    }

    // ---- Feuille de match ---------------------------------------------------------------------------------------

    @Override
    public VuesSaisie.FeuilleSaisie feuille(Long matchId) {
        Match m = charger(matchId);
        Competition c = competition(m);
        List<JoueurEngage> domicile = competitions.effectif(c.id(), m.domicileId());
        List<JoueurEngage> exterieur = competitions.effectif(c.id(), m.exterieurId());
        LocalDateTime maintenant = LocalDateTime.now(horloge);

        Brouillon brouillon = saisies.brouillon(matchId).orElse(null);
        SaisieFeuille saisie;
        VuesSaisie.Source source;
        if (brouillon != null) {
            saisie = brouillon.saisie();
            source = VuesSaisie.Source.BROUILLON;
        } else if (m.statut().joue()) {
            saisie = SaisieFeuille.depuis(m, competitions.lignesMatch(matchId));
            source = VuesSaisie.Source.PUBLIEE;
        } else {
            saisie = SaisieFeuille.vierge();
            source = VuesSaisie.Source.NOUVELLE;
        }
        List<Anomalie> anomalies = ControleSaisie.verifier(m, saisie, maintenant);
        if (source == VuesSaisie.Source.NOUVELLE) {
            // Feuille vierge : seule l'information « pas encore joué » est utile avant de commencer.
            anomalies = anomalies.stream().filter(a -> a.code().equals("MATCH_A_VENIR")).toList();
        }
        Set<Long> joueurs = new HashSet<>();
        Stream.concat(domicile.stream(), exterieur.stream()).forEach(j -> joueurs.add(j.joueurId()));
        saisie.lignes().forEach(l -> joueurs.add(l.joueurId()));
        return new VuesSaisie.FeuilleSaisie(m, c, domicile, exterieur, saisie, source, brouillon, anomalies,
                journal.derniers(HISTORIQUE_MATCH, matchId), refs(List.of(m), joueurs, List.of(c)));
    }

    @Override
    public VuesSaisie.ResultatSaisie controler(Long matchId, SaisieFeuille saisie) {
        Match m = charger(matchId);
        valider(m, saisie);
        List<Anomalie> anomalies = ControleSaisie.verifier(m, saisie, LocalDateTime.now(horloge));
        return new VuesSaisie.ResultatSaisie(m, anomalies, ControleSaisie.publiable(anomalies), false,
                refs(List.of(m), List.of(), List.of()));
    }

    @Override
    public VuesSaisie.ResultatSaisie enregistrerBrouillon(Long matchId, SaisieFeuille saisie, Acteur acteur) {
        Match m = charger(matchId);
        valider(m, saisie);
        if (m.statut().joue()) {
            exigerAdministrateur(acteur, "Seul un administrateur peut corriger une feuille déjà publiée.");
        }
        Instant maintenant = horloge.instant();
        saisies.enregistrerBrouillon(new Brouillon(matchId, saisie, acteur.compteId(), acteur.nom(), maintenant));
        tracer(acteur, ActionJournal.BROUILLON, m, resume(m, saisie), maintenant);
        List<Anomalie> anomalies = ControleSaisie.verifier(m, saisie, LocalDateTime.now(horloge));
        return new VuesSaisie.ResultatSaisie(m, anomalies, ControleSaisie.publiable(anomalies), false,
                refs(List.of(m), List.of(), List.of()));
    }

    @Override
    public void abandonnerBrouillon(Long matchId, Acteur acteur) {
        Match m = charger(matchId);
        if (saisies.brouillon(matchId).isEmpty()) {
            return;
        }
        Instant maintenant = horloge.instant();
        saisies.supprimerBrouillon(matchId);
        tracer(acteur, ActionJournal.ABANDON, m, affiche(m), maintenant);
    }

    @Override
    public VuesSaisie.ResultatSaisie publier(Long matchId, SaisieFeuille saisie, Acteur acteur) {
        Match m = charger(matchId);
        valider(m, saisie);
        boolean correction = m.statut().joue();
        if (correction) {
            exigerAdministrateur(acteur, "Seul un administrateur peut corriger une feuille déjà publiée.");
        }
        List<Anomalie> anomalies = ControleSaisie.verifier(m, saisie, LocalDateTime.now(horloge));
        List<String> erreurs = anomalies.stream().filter(a -> a.gravite() == Anomalie.Gravite.ERREUR)
                .map(Anomalie::message).toList();
        if (!erreurs.isEmpty()) {
            throw new RegleMetierException("FEUILLE_NON_PUBLIABLE", erreurs.size() == 1
                    ? "La feuille contient une erreur : corrigez-la avant de publier."
                    : "La feuille contient " + erreurs.size() + " erreurs : corrigez-les avant de publier.",
                    Map.of("erreurs", erreurs));
        }
        Instant maintenant = horloge.instant();
        SaisieFeuille publiee = saisie.normalisee(m);
        saisies.publier(matchId, publiee, maintenant);
        saisies.supprimerBrouillon(matchId);
        tracer(acteur, correction ? ActionJournal.CORRECTION : ActionJournal.PUBLICATION, m, resume(m, publiee),
                maintenant);
        Match apres = charger(matchId);
        return new VuesSaisie.ResultatSaisie(apres, anomalies, true, true, refs(List.of(apres), List.of(), List.of()));
    }

    // ---- Calendrier ---------------------------------------------------------------------------------------------

    @Override
    public void reporter(Long matchId, Acteur acteur) {
        exigerAdministrateur(acteur, "Seul un administrateur peut reporter un match.");
        Match m = charger(matchId);
        exigerNonJoue(m);
        Instant maintenant = horloge.instant();
        saisies.programmer(matchId, StatutMatch.REPORTE, m.dateHeure(), m.salle(), maintenant);
        tracer(acteur, ActionJournal.REPORT, m, affiche(m) + " : reporté à une date à fixer", maintenant);
    }

    @Override
    public void programmer(Long matchId, LocalDateTime dateHeure, String salle, Acteur acteur) {
        exigerAdministrateur(acteur, "Seul un administrateur peut modifier le calendrier.");
        if (dateHeure == null) {
            throw new DonneesInvalidesException("DATE_MANQUANTE", "Indiquez la nouvelle date du match.");
        }
        Match m = charger(matchId);
        exigerNonJoue(m);
        String lieu = salle == null || salle.isBlank() ? m.salle() : salle.trim();
        Instant maintenant = horloge.instant();
        saisies.programmer(matchId, StatutMatch.PROGRAMME, dateHeure, lieu, maintenant);
        tracer(acteur, ActionJournal.PROGRAMMATION, m, affiche(m) + " : " + DATE.format(dateHeure)
                + (lieu == null ? "" : ", " + lieu), maintenant);
    }

    @Override
    public List<EntreeJournal> journal(int limite) {
        return journal.derniers(Math.max(1, Math.min(JOURNAL_MAX, limite)), null);
    }

    // ---- Outils -------------------------------------------------------------------------------------------------

    private void valider(Match m, SaisieFeuille saisie) {
        if (saisie == null) {
            throw new DonneesInvalidesException("SAISIE_MANQUANTE", "Aucune feuille transmise.");
        }
        Competition c = competition(m);
        ControleSaisie.exigerValide(m, saisie, joueurs(c.id(), m.domicileId()), joueurs(c.id(), m.exterieurId()));
    }

    private Set<Long> joueurs(String competitionId, Long equipeId) {
        return competitions.effectif(competitionId, equipeId).stream().map(JoueurEngage::joueurId)
                .collect(Collectors.toSet());
    }

    private static void exigerAdministrateur(Acteur acteur, String message) {
        if (acteur == null || !acteur.administrateur()) {
            throw new AccesRefuseException(message);
        }
    }

    private static void exigerNonJoue(Match m) {
        if (m.statut().joue()) {
            throw new RegleMetierException("MATCH_DEJA_JOUE",
                    "Ce match a déjà un résultat publié : le calendrier ne peut plus changer.", Map.of());
        }
    }

    private Match charger(Long id) {
        return competitions.match(id).orElseThrow(() -> new RessourceIntrouvableException("Match", id));
    }

    private Competition competition(Match m) {
        return competitions.competition(m.competitionId())
                .orElseThrow(() -> new RessourceIntrouvableException("Compétition", m.competitionId()));
    }

    private void tracer(Acteur acteur, ActionJournal action, Match m, String resume, Instant quand) {
        journal.ajouter(new EntreeJournal(null, quand, acteur.compteId(), acteur.nom(), action, m.id(), resume));
    }

    /** « N1 Hommes · J9 · ABC – JCA ». */
    private String affiche(Match m) {
        Map<Long, Equipe> equipes = referentiel.equipes(List.of(m.domicileId(), m.exterieurId()));
        String competition = competitions.competition(m.competitionId()).map(Competition::nom).orElse(m.competitionId());
        return competition + (m.journee() == null ? "" : " · J" + m.journee()) + " · " + nom(equipes, m.domicileId())
                + " – " + nom(equipes, m.exterieurId());
    }

    /** « N1 Hommes · J9 · ABC 78-74 JCA (22 lignes) ». */
    private String resume(Match m, SaisieFeuille s) {
        Map<Long, Equipe> equipes = referentiel.equipes(List.of(m.domicileId(), m.exterieurId()));
        String competition = competitions.competition(m.competitionId()).map(Competition::nom).orElse(m.competitionId());
        String prefixe = competition + (m.journee() == null ? "" : " · J" + m.journee()) + " · ";
        if (s.forfait()) {
            return prefixe + nom(equipes, m.domicileId()) + " – " + nom(equipes, m.exterieurId()) + " : forfait de "
                    + nom(equipes, s.forfaitEquipeId());
        }
        String score = s.scoreDomicile() == null || s.scoreExterieur() == null ? "–"
                : s.scoreDomicile() + "-" + s.scoreExterieur();
        return prefixe + nom(equipes, m.domicileId()) + " " + score + " " + nom(equipes, m.exterieurId())
                + (s.lignes().isEmpty() ? " (score seul)" : " (" + s.lignes().size() + " joueurs)");
    }

    private static String nom(Map<Long, Equipe> equipes, Long id) {
        Equipe e = equipes.get(id);
        return e == null ? "Équipe " + id : e.nomCourt();
    }

    private Vues.Refs refs(List<Match> matchs, Collection<Long> joueurs, List<Competition> cs) {
        Set<Long> equipes = new HashSet<>();
        matchs.forEach(m -> {
            equipes.add(m.domicileId());
            equipes.add(m.exterieurId());
        });
        Map<String, Competition> parId = new LinkedHashMap<>();
        cs.forEach(c -> parId.put(c.id(), c));
        matchs.stream().map(Match::competitionId).filter(id -> !parId.containsKey(id)).distinct()
                .forEach(id -> competitions.competition(id).ifPresent(c -> parId.put(c.id(), c)));
        Set<Long> j = joueurs.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        return new Vues.Refs(equipes.isEmpty() ? Map.of() : referentiel.equipes(equipes),
                j.isEmpty() ? Map.of() : referentiel.joueurs(j), parId);
    }
}
