package org.fibb.adapters.driven.impl;

import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.competitions.StatutMatch;
import org.fibb.domain.models.saisie.Brouillon;
import org.fibb.domain.models.saisie.SaisieFeuille;
import org.fibb.domain.ports.driven.SaisieRepo;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Brouillons (feuille complète en JSON, tant qu'elle n'est pas publiée) et écriture du résultat officiel : le match,
 * ses périodes et sa feuille sont remplacés d'un bloc, dans la transaction du service.
 */
@Repository
public class SaisieRepoJdbc implements SaisieRepo {

    private final JdbcClient jdbc;
    private final JdbcTemplate template;
    private final ObjectMapper json;
    private final RowMapper<Brouillon> brouillonMapper;

    public SaisieRepoJdbc(JdbcClient jdbc, JdbcTemplate template, ObjectMapper json) {
        this.jdbc = jdbc;
        this.template = template;
        this.json = json;
        this.brouillonMapper = (rs, i) -> new Brouillon(rs.getLong("rencontre_id"),
                json.readValue(rs.getString("contenu"), SaisieFeuille.class), (Long) rs.getObject("compte_id"),
                rs.getString("auteur"), rs.getTimestamp("maj_le").toInstant());
    }

    @Override
    public Optional<Brouillon> brouillon(Long matchId) {
        return jdbc.sql("select * from brouillon_feuille where rencontre_id = ?").param(matchId).query(brouillonMapper)
                .optional();
    }

    @Override
    public Map<Long, Brouillon> brouillons(Collection<Long> matchIds) {
        Map<Long, Brouillon> res = new HashMap<>();
        if (matchIds.isEmpty()) {
            return res;
        }
        jdbc.sql("select * from brouillon_feuille where rencontre_id = any(?)")
                .param(matchIds.toArray(Long[]::new)).query(brouillonMapper).list()
                .forEach(b -> res.put(b.matchId(), b));
        return res;
    }

    @Override
    public void enregistrerBrouillon(Brouillon b) {
        jdbc.sql("""
                        insert into brouillon_feuille (rencontre_id, contenu, compte_id, auteur, maj_le)
                        values (?, cast(? as jsonb), ?, ?, ?)
                        on conflict (rencontre_id) do update set contenu = excluded.contenu,
                            compte_id = excluded.compte_id, auteur = excluded.auteur, maj_le = excluded.maj_le
                        """)
                .params(b.matchId(), json.writeValueAsString(b.saisie()), b.compteId(), b.auteur(),
                        Timestamp.from(b.majLe()))
                .update();
    }

    @Override
    public void supprimerBrouillon(Long matchId) {
        jdbc.sql("delete from brouillon_feuille where rencontre_id = ?").param(matchId).update();
    }

    @Override
    public void publier(Long matchId, SaisieFeuille s, Instant quand) {
        jdbc.sql("""
                        update rencontre set statut = ?, score_domicile = ?, score_exterieur = ?, forfait_equipe_id = ?,
                            maj_le = ?
                        where id = ?
                        """)
                .params(s.statut().name(), s.scoreDomicile(), s.scoreExterieur(), s.forfaitEquipeId(),
                        Timestamp.from(quand), matchId)
                .update();
        jdbc.sql("delete from periode where rencontre_id = ?").param(matchId).update();
        jdbc.sql("delete from ligne_stat where rencontre_id = ?").param(matchId).update();
        periodes(matchId, s.periodes());
        lignes(s.lignes());
    }

    @Override
    public void programmer(Long matchId, StatutMatch statut, LocalDateTime dateHeure, String salle, Instant quand) {
        jdbc.sql("update rencontre set statut = ?, date_heure = ?, salle = ?, maj_le = ? where id = ?")
                .params(statut.name(), dateHeure == null ? null : Timestamp.valueOf(dateHeure), salle,
                        Timestamp.from(quand), matchId)
                .update();
    }

    private void periodes(long rencontre, List<Periode> periodes) {
        template.batchUpdate("insert into periode (rencontre_id, numero, score_domicile, score_exterieur) values (?, ?, ?, ?)",
                periodes, periodes.size() + 1, (ps, p) -> {
                    ps.setLong(1, rencontre);
                    ps.setInt(2, p.numero());
                    ps.setInt(3, p.domicile());
                    ps.setInt(4, p.exterieur());
                });
    }

    private void lignes(List<LigneStat> lignes) {
        template.batchUpdate("""
                        insert into ligne_stat (rencontre_id, equipe_id, joueur_id, titulaire, minutes, tirs2_reussis, tirs2_tentes,
                            tirs3_reussis, tirs3_tentes, lf_reussis, lf_tentes, rebonds_offensifs, rebonds_defensifs, passes,
                            balles_perdues, interceptions, contres, fautes, fautes_provoquees, plus_moins, points)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, lignes, lignes.size() + 1, (ps, l) -> {
                    ps.setLong(1, l.matchId());
                    ps.setLong(2, l.equipeId());
                    ps.setLong(3, l.joueurId());
                    ps.setBoolean(4, l.titulaire());
                    ps.setInt(5, l.minutes());
                    ps.setInt(6, l.tirs2Reussis());
                    ps.setInt(7, l.tirs2Tentes());
                    ps.setInt(8, l.tirs3Reussis());
                    ps.setInt(9, l.tirs3Tentes());
                    ps.setInt(10, l.lfReussis());
                    ps.setInt(11, l.lfTentes());
                    ps.setInt(12, l.rebondsOffensifs());
                    ps.setInt(13, l.rebondsDefensifs());
                    ps.setInt(14, l.passes());
                    ps.setInt(15, l.ballesPerdues());
                    ps.setInt(16, l.interceptions());
                    ps.setInt(17, l.contres());
                    ps.setInt(18, l.fautes());
                    ps.setInt(19, l.fautesProvoquees());
                    ps.setObject(20, l.plusMoins());
                    ps.setObject(21, l.pointsSeuls());
                });
    }
}
