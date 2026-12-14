package org.fibb.adapters.driven.impl;

import org.fibb.domain.models.competitions.Competition;
import org.fibb.domain.models.competitions.JoueurEngage;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.MembreStaff;
import org.fibb.domain.models.competitions.Participation;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.competitions.Phase;
import org.fibb.domain.models.competitions.StatutMatch;
import org.fibb.domain.models.referentiel.Division;
import org.fibb.domain.models.referentiel.Genre;
import org.fibb.domain.ports.driven.CompetitionRepo;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class CompetitionRepoJdbc implements CompetitionRepo {

    private static final String COMPETITION = "select * from competition";
    private static final RowMapper<Competition> COMPETITION_MAPPER = (rs, i) -> new Competition(rs.getString("id"),
            rs.getString("saison_id"), Division.valueOf(rs.getString("division")), Genre.valueOf(rs.getString("genre")),
            rs.getString("nom"), (Integer) rs.getObject("journees_prevues"), rs.getInt("qualifies_playoffs"),
            rs.getBoolean("demo"), rs.getString("note"), rs.getBoolean("feuilles_detaillees"));

    private static final String MATCH = """
            select r.*, exists(select 1 from ligne_stat l where l.rencontre_id = r.id) as feuille
            from rencontre r
            """;
    private static final String LIGNE = "select l.* from ligne_stat l";

    private final JdbcClient jdbc;
    private final RowMapper<Match> matchMapper = this::match;
    private final RowMapper<LigneStat> ligneMapper = this::ligne;

    public CompetitionRepoJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Competition> competitions(String saisonId) {
        return jdbc.sql(COMPETITION + " where saison_id = ? order by case division when 'N1' then 1 when 'N2' then 2 "
                        + "when 'N3' then 3 when 'N4' then 4 else 5 end, genre desc")
                .param(saisonId).query(COMPETITION_MAPPER).list();
    }

    @Override
    public Optional<Competition> competition(String id) {
        return jdbc.sql(COMPETITION + " where id = ?").param(id).query(COMPETITION_MAPPER).optional();
    }

    @Override
    public List<Participation> participations(String competitionId) {
        return jdbc.sql("select * from participation where competition_id = ? order by groupe nulls first, equipe_id")
                .param(competitionId)
                .query((rs, i) -> new Participation(rs.getString("competition_id"), rs.getLong("equipe_id"),
                        rs.getString("groupe")))
                .list();
    }

    @Override
    public List<Competition> competitionsEquipe(Long equipeId) {
        return jdbc.sql("select c.* from competition c join participation p on p.competition_id = c.id "
                        + "where p.equipe_id = ? order by c.saison_id desc, c.division")
                .param(equipeId).query(COMPETITION_MAPPER).list();
    }

    @Override
    public List<Match> matchs(String competitionId) {
        return avecPeriodes(jdbc.sql(MATCH + " where r.competition_id = ? order by r.date_heure, r.id")
                .param(competitionId).query(matchMapper).list());
    }

    @Override
    public Optional<Match> match(Long id) {
        return avecPeriodes(jdbc.sql(MATCH + " where r.id = ?").param(id).query(matchMapper).list())
                .stream().findFirst();
    }

    @Override
    public List<Match> matchsParIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return avecPeriodes(jdbc.sql(MATCH + " where r.id = any(?) order by r.date_heure")
                .param(ids.stream().distinct().toArray(Long[]::new)).query(matchMapper).list());
    }

    @Override
    public List<Match> matchsEquipe(Long equipeId) {
        return avecPeriodes(jdbc.sql(MATCH + " where r.equipe_domicile_id = ? or r.equipe_exterieur_id = ? "
                        + "order by r.date_heure, r.id")
                .param(equipeId).param(equipeId).query(matchMapper).list());
    }

    @Override
    public List<Match> matchsEntre(LocalDateTime debut, LocalDateTime fin) {
        return avecPeriodes(jdbc.sql(MATCH + " where r.date_heure between ? and ? order by r.date_heure, r.id")
                .param(Timestamp.valueOf(debut)).param(Timestamp.valueOf(fin)).query(matchMapper).list());
    }

    @Override
    public List<LigneStat> lignes(String competitionId) {
        return jdbc.sql(LIGNE + " join rencontre r on r.id = l.rencontre_id where r.competition_id = ?")
                .param(competitionId).query(ligneMapper).list();
    }

    @Override
    public List<LigneStat> lignesMatch(Long matchId) {
        return jdbc.sql(LIGNE + " where l.rencontre_id = ? order by l.equipe_id, l.titulaire desc, l.minutes desc")
                .param(matchId).query(ligneMapper).list();
    }

    @Override
    public List<LigneStat> lignesJoueur(Long joueurId) {
        return jdbc.sql(LIGNE + " where l.joueur_id = ?").param(joueurId).query(ligneMapper).list();
    }

    @Override
    public List<JoueurEngage> effectif(String competitionId, Long equipeId) {
        return jdbc.sql("select * from effectif where competition_id = ? and (cast(? as bigint) is null or equipe_id = ?) "
                        + "order by numero nulls last, joueur_id")
                .param(competitionId).param(equipeId).param(equipeId)
                .query((rs, i) -> new JoueurEngage(rs.getString("competition_id"), rs.getLong("equipe_id"),
                        rs.getLong("joueur_id"), (Integer) rs.getObject("numero")))
                .list();
    }

    @Override
    public List<JoueurEngage> engagementsJoueur(Long joueurId) {
        return jdbc.sql("select e.* from effectif e join competition c on c.id = e.competition_id "
                        + "where e.joueur_id = ? order by c.saison_id desc")
                .param(joueurId)
                .query((rs, i) -> new JoueurEngage(rs.getString("competition_id"), rs.getLong("equipe_id"),
                        rs.getLong("joueur_id"), (Integer) rs.getObject("numero")))
                .list();
    }

    @Override
    public List<MembreStaff> staff(String competitionId, Long equipeId) {
        return jdbc.sql("select * from staff where competition_id = ? and equipe_id = ? order by type desc, id")
                .param(competitionId).param(equipeId)
                .query((rs, i) -> new MembreStaff(rs.getString("competition_id"), rs.getLong("equipe_id"),
                        rs.getString("nom"), rs.getString("fonction"), MembreStaff.TypeStaff.valueOf(rs.getString("type"))))
                .list();
    }

    private Match match(ResultSet rs, int i) throws SQLException {
        Timestamp date = rs.getTimestamp("date_heure");
        return new Match(rs.getLong("id"), rs.getString("competition_id"), Phase.valueOf(rs.getString("phase")),
                (Integer) rs.getObject("journee"), rs.getString("libelle_phase"),
                date == null ? null : date.toLocalDateTime(), rs.getString("salle"),
                rs.getLong("equipe_domicile_id"), rs.getLong("equipe_exterieur_id"),
                StatutMatch.valueOf(rs.getString("statut")), (Integer) rs.getObject("score_domicile"),
                (Integer) rs.getObject("score_exterieur"), (Long) rs.getObject("forfait_equipe_id"), List.of(),
                rs.getBoolean("feuille"), rs.getBoolean("demo"));
    }

    private List<Match> avecPeriodes(List<Match> matchs) {
        if (matchs.isEmpty()) {
            return matchs;
        }
        Map<Long, List<Periode>> periodes = new HashMap<>();
        jdbc.sql("select * from periode where rencontre_id = any(?) order by rencontre_id, numero")
                .param(matchs.stream().map(Match::id).toArray(Long[]::new))
                .query(rs -> {
                    periodes.computeIfAbsent(rs.getLong("rencontre_id"), k -> new ArrayList<>())
                            .add(new Periode(rs.getInt("numero"), rs.getInt("score_domicile"), rs.getInt("score_exterieur")));
                });
        if (periodes.isEmpty()) {
            return matchs;
        }
        return matchs.stream().map(m -> periodes.containsKey(m.id())
                ? new Match(m.id(), m.competitionId(), m.phase(), m.journee(), m.libellePhase(), m.dateHeure(), m.salle(),
                m.domicileId(), m.exterieurId(), m.statut(), m.scoreDomicile(), m.scoreExterieur(), m.forfaitEquipeId(),
                periodes.get(m.id()), m.feuille(), m.demo())
                : m).toList();
    }

    private LigneStat ligne(ResultSet rs, int i) throws SQLException {
        return new LigneStat(rs.getLong("rencontre_id"), rs.getLong("equipe_id"), rs.getLong("joueur_id"),
                rs.getBoolean("titulaire"), rs.getInt("minutes"), rs.getInt("tirs2_reussis"), rs.getInt("tirs2_tentes"),
                rs.getInt("tirs3_reussis"), rs.getInt("tirs3_tentes"), rs.getInt("lf_reussis"), rs.getInt("lf_tentes"),
                rs.getInt("rebonds_offensifs"), rs.getInt("rebonds_defensifs"), rs.getInt("passes"),
                rs.getInt("balles_perdues"), rs.getInt("interceptions"), rs.getInt("contres"), rs.getInt("fautes"),
                rs.getInt("fautes_provoquees"), (Integer) rs.getObject("plus_moins"), (Integer) rs.getObject("points"));
    }
}
