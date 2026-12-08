package org.fibb.domain.services;

import org.fibb.domain.ddd.DomaineService;
import org.fibb.domain.models.competitions.Competition;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.StatutMatch;
import org.fibb.domain.models.contenus.Evenement;
import org.fibb.domain.models.referentiel.Division;
import org.fibb.domain.models.referentiel.Saison;
import org.fibb.domain.models.vues.Vues;
import org.fibb.domain.ports.driven.CompetitionRepo;
import org.fibb.domain.ports.driven.ContenusRepo;
import org.fibb.domain.ports.driven.ReferentielRepo;
import org.fibb.domain.ports.driver.ConsultationAccueil;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@DomaineService
public class AccueilService implements ConsultationAccueil {

    private final CompetitionRepo competitions;
    private final ReferentielRepo referentiel;
    private final ContenusRepo contenus;
    private final CompetitionsService championnats;
    private final Clock horloge;

    public AccueilService(CompetitionRepo competitions, ReferentielRepo referentiel, ContenusRepo contenus,
                          CompetitionsService championnats, Clock horloge) {
        this.competitions = competitions;
        this.referentiel = referentiel;
        this.contenus = contenus;
        this.championnats = championnats;
        this.horloge = horloge;
    }

    @Override
    public Vues.VueAccueil accueil() {
        Saison saison = referentiel.saisonCourante().orElse(null);
        List<Competition> cs = saison == null ? List.of() : competitions.competitions(saison.id());
        List<Match> tous = cs.stream().flatMap(c -> competitions.matchs(c.id()).stream()).toList();
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        List<Match> resultats = tous.stream().filter(Match::joue)
                .sorted(CompetitionsService.parDate().reversed()).limit(12).toList();
        List<Match> aVenir = tous.stream()
                .filter(m -> m.statut() == StatutMatch.PROGRAMME && m.dateHeure() != null && m.dateHeure().isAfter(maintenant))
                .sorted(CompetitionsService.parDate()).limit(12).toList();
        List<Competition> n1 = cs.stream().filter(c -> c.division() == Division.N1).toList();
        List<Vues.VueClassement> classements = n1.stream().map(c -> championnats.classement(c.id())).toList();
        List<Vues.VueLeaders> leaders = n1.stream().map(c -> championnats.leaders(c.id(), 5)).toList();
        LocalDate aujourdhui = maintenant.toLocalDate();
        List<Evenement> evenements = contenus.evenements().stream()
                .sorted(Comparator.comparing((Evenement e) -> e.fin() != null && e.fin().isBefore(aujourdhui))
                        .thenComparing(Evenement::debut, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(4).toList();
        int joues = (int) tous.stream().filter(Match::joue).count();
        int points = tous.stream().filter(Match::joue).mapToInt(m -> m.scoreDomicile() + m.scoreExterieur()).sum();
        var chiffres = new Vues.Chiffres(referentiel.nombreClubs(), referentiel.nombreJoueurs(), cs.size(), joues, points);
        List<Long> equipes = Stream.concat(resultats.stream(), aVenir.stream())
                .flatMap(m -> Stream.of(m.domicileId(), m.exterieurId())).filter(Objects::nonNull).distinct().toList();
        List<Long> joueurs = new ArrayList<>();
        leaders.forEach(l -> l.leaders().values().forEach(ls -> ls.forEach(x -> joueurs.add(x.joueurId()))));
        return new Vues.VueAccueil(saison, resultats, aVenir, classements, leaders,
                contenus.actualites(0, 7, null, null).elements(), contenus.videos(0, 6).elements(), evenements,
                cs.stream().map(championnats::resume).toList(), chiffres,
                championnats.refs(equipes, joueurs, cs));
    }
}
