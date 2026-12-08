package org.fibb.adapters.driven.impl;

import org.fibb.domain.models.saisie.ActionJournal;
import org.fibb.domain.models.saisie.EntreeJournal;
import org.fibb.domain.ports.driven.JournalRepo;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;

@Repository
public class JournalRepoJdbc implements JournalRepo {

    private static final RowMapper<EntreeJournal> MAPPER = (rs, i) -> new EntreeJournal(rs.getLong("id"),
            rs.getTimestamp("quand").toInstant(), (Long) rs.getObject("compte_id"), rs.getString("auteur"),
            ActionJournal.valueOf(rs.getString("action")), (Long) rs.getObject("rencontre_id"), rs.getString("resume"));

    private final JdbcClient jdbc;

    public JournalRepoJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void ajouter(EntreeJournal e) {
        String resume = e.resume().length() > 500 ? e.resume().substring(0, 499) + "…" : e.resume();
        jdbc.sql("insert into journal (quand, compte_id, auteur, action, rencontre_id, resume) values (?, ?, ?, ?, ?, ?)")
                .params(Timestamp.from(e.quand()), e.compteId(), e.auteur(), e.action().name(), e.matchId(), resume)
                .update();
    }

    @Override
    public List<EntreeJournal> derniers(int limite, Long matchId) {
        return jdbc.sql("select * from journal where (cast(? as bigint) is null or rencontre_id = ?) "
                        + "order by quand desc, id desc limit ?")
                .params(matchId, matchId, limite).query(MAPPER).list();
    }
}
