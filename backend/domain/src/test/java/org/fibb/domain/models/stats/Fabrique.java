package org.fibb.domain.models.stats;

import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.competitions.Phase;
import org.fibb.domain.models.competitions.StatutMatch;

import java.time.LocalDateTime;
import java.util.List;

final class Fabrique {

    private static long sequence = 1;

    private Fabrique() {
    }

    static Match match(long dom, long ext, int sd, int se, int journee) {
        return new Match(sequence++, "test", Phase.SAISON_REGULIERE, journee, "J" + journee,
                LocalDateTime.of(2026, 10, 1, 18, 0).plusDays(7L * journee), "Palais des sports", dom, ext,
                StatutMatch.TERMINE, sd, se, null, List.of(), false, false);
    }

    static Match forfait(long dom, long ext, long forfaitDe, int journee) {
        boolean domForfait = forfaitDe == dom;
        return new Match(sequence++, "test", Phase.SAISON_REGULIERE, journee, "J" + journee,
                LocalDateTime.of(2026, 10, 1, 18, 0).plusDays(7L * journee), null, dom, ext, StatutMatch.FORFAIT,
                domForfait ? 0 : 20, domForfait ? 20 : 0, forfaitDe, List.of(), false, false);
    }

    static Match playoff(Phase phase, long dom, long ext, int sd, int se, int jour) {
        return new Match(sequence++, "test", phase, null, phase.libelle(),
                LocalDateTime.of(2027, 5, 1, 18, 0).plusDays(jour), null, dom, ext, StatutMatch.TERMINE, sd, se,
                null, List.of(), false, false);
    }

    static Match avecPeriodes(Match m, List<Periode> p) {
        return new Match(m.id(), m.competitionId(), m.phase(), m.journee(), m.libellePhase(), m.dateHeure(),
                m.salle(), m.domicileId(), m.exterieurId(), m.statut(), m.scoreDomicile(), m.scoreExterieur(),
                m.forfaitEquipeId(), p, true, false);
    }

    /** Ligne simple : t2r/t2t, t3r/t3t, lfr/lft, rebonds def, passes, balles perdues. */
    static LigneStat ligne(long match, long equipe, long joueur, int minutes, int t2r, int t2t, int t3r, int t3t,
                           int lfr, int lft, int rd, int pd, int bp) {
        return new LigneStat(match, equipe, joueur, false, minutes, t2r, t2t, t3r, t3t, lfr, lft, 0, rd, pd, bp, 0,
                0, 0, 0, null);
    }
}
