package org.fibb.adapters.responses;

import org.fibb.adapters.responses.ReponsesAdmin.*;
import org.fibb.domain.exceptions.DonneesInvalidesException;
import org.fibb.domain.models.competitions.JoueurEngage;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.competitions.StatutMatch;
import org.fibb.domain.models.saisie.Brouillon;
import org.fibb.domain.models.saisie.Compte;
import org.fibb.domain.models.saisie.EntreeJournal;
import org.fibb.domain.models.saisie.SaisieFeuille;
import org.fibb.domain.models.saisie.VuesSaisie;

import java.util.Comparator;
import java.util.List;

/** Passage des vues du back-office aux réponses JSON, et des saisies reçues au domaine. */
public final class ConvertisseurAdmin {

    private ConvertisseurAdmin() {
    }

    public static CompteDto compte(Compte c) {
        return new CompteDto(c.id(), c.email(), c.nom(), c.role().name(), c.role().libelle());
    }

    public static SemaineDto semaine(VuesSaisie.VueSemaine v) {
        Convertisseur c = new Convertisseur(v.refs());
        return new SemaineDto(v.debut(), v.fin(), v.debut().minusWeeks(1), v.debut().plusWeeks(1),
                v.refs().competitions().values().stream().map(Convertisseur::competition).toList(),
                v.matchs().stream().map(l -> ligne(l, c)).toList(),
                v.enRetard().stream().map(l -> ligne(l, c)).toList());
    }

    private static LigneSemaineDto ligne(VuesSaisie.LigneSemaine l, Convertisseur c) {
        return new LigneSemaineDto(c.match(l.match()), l.etat().name(), brouillon(l.brouillon()), l.erreurs(),
                l.alertes());
    }

    private static BrouillonDto brouillon(Brouillon b) {
        return b == null ? null : new BrouillonDto(b.auteur(), b.majLe());
    }

    public static FeuilleSaisieDto feuille(VuesSaisie.FeuilleSaisie f) {
        Convertisseur c = new Convertisseur(f.refs());
        return new FeuilleSaisieDto(c.match(f.match()), Convertisseur.competition(f.competition()),
                equipe(f.match().domicileId(), f.effectifDomicile(), c),
                equipe(f.match().exterieurId(), f.effectifExterieur(), c), saisie(f.saisie()), f.source().name(),
                brouillon(f.brouillon()), f.anomalies().stream().map(c::anomalie).toList(),
                f.historique().stream().map(ConvertisseurAdmin::journal).toList());
    }

    /** Effectif dans l'ordre des numéros de maillot, comme sur une feuille de match. */
    private static EquipeFeuilleDto equipe(Long id, List<JoueurEngage> effectif, Convertisseur c) {
        return new EquipeFeuilleDto(c.equipe(id), effectif.stream()
                .sorted(Comparator.comparing(JoueurEngage::numero, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(j -> new JoueurFeuilleDto(c.joueur(j.joueurId()), j.numero()))
                .toList());
    }

    public static ResultatSaisieDto resultat(VuesSaisie.ResultatSaisie r) {
        Convertisseur c = new Convertisseur(r.refs());
        return new ResultatSaisieDto(c.match(r.match()), r.anomalies().stream().map(c::anomalie).toList(),
                r.publiable(), r.publiee());
    }

    public static EntreeJournalDto journal(EntreeJournal e) {
        return new EntreeJournalDto(e.id(), e.quand(), e.auteur(), e.action().name(), e.action().libelle(),
                e.matchId(), e.resume());
    }

    public static SaisieDto saisie(SaisieFeuille s) {
        return new SaisieDto(s.statut().name(), s.scoreDomicile(), s.scoreExterieur(), s.forfaitEquipeId(),
                s.periodes().stream().map(p -> new PeriodeSaisieDto(p.numero(), p.domicile(), p.exterieur())).toList(),
                s.lignes().stream().map(l -> new LigneSaisieDto(l.equipeId(), l.joueurId(), l.titulaire(), l.minutes(),
                        l.tirs2Reussis(), l.tirs2Tentes(), l.tirs3Reussis(), l.tirs3Tentes(), l.lfReussis(),
                        l.lfTentes(), l.rebondsOffensifs(), l.rebondsDefensifs(), l.passes(), l.ballesPerdues(),
                        l.interceptions(), l.contres(), l.fautes(), l.fautesProvoquees(), l.plusMoins(),
                        l.pointsSeuls())).toList());
    }

    public static SaisieFeuille saisie(SaisieDto d) {
        if (d == null) {
            return null;
        }
        StatutMatch statut;
        try {
            statut = StatutMatch.valueOf(String.valueOf(d.statut()));
        } catch (IllegalArgumentException e) {
            throw new DonneesInvalidesException("STATUT_INVALIDE", "Statut de match inconnu : " + d.statut() + ".");
        }
        List<Periode> periodes = d.periodes() == null ? List.of() : d.periodes().stream()
                .map(p -> new Periode(p.numero() == null ? -1 : p.numero(), n(p.domicile()), n(p.exterieur())))
                .toList();
        List<LigneStat> lignes = d.lignes() == null ? List.of() : d.lignes().stream()
                .map(l -> l.points() != null ? LigneStat.pointsSeulement(null, l.equipeId(), l.joueurId(), l.points())
                        : new LigneStat(null, l.equipeId(), l.joueurId(), Boolean.TRUE.equals(l.titulaire()),
                        n(l.minutes()), n(l.tirs2Reussis()), n(l.tirs2Tentes()), n(l.tirs3Reussis()),
                        n(l.tirs3Tentes()), n(l.lfReussis()), n(l.lfTentes()), n(l.rebondsOffensifs()),
                        n(l.rebondsDefensifs()), n(l.passes()), n(l.ballesPerdues()), n(l.interceptions()),
                        n(l.contres()), n(l.fautes()), n(l.fautesProvoquees()), l.plusMoins()))
                .toList();
        return new SaisieFeuille(statut, d.scoreDomicile(), d.scoreExterieur(), d.forfaitEquipeId(), periodes, lignes);
    }

    private static int n(Integer v) {
        return v == null ? 0 : v;
    }
}
