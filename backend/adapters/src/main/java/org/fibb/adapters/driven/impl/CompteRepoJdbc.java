package org.fibb.adapters.driven.impl;

import org.fibb.domain.models.saisie.Compte;
import org.fibb.domain.models.saisie.Role;
import org.fibb.domain.ports.driven.CompteRepo;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

@Repository
public class CompteRepoJdbc implements CompteRepo {

    private static final RowMapper<Compte> MAPPER = (rs, i) -> {
        Timestamp connexion = rs.getTimestamp("derniere_connexion");
        return new Compte(rs.getLong("id"), rs.getString("email"), rs.getString("nom"), Role.valueOf(rs.getString("role")),
                rs.getString("mot_de_passe"), rs.getBoolean("actif"), connexion == null ? null : connexion.toInstant());
    };

    private final JdbcClient jdbc;

    public CompteRepoJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Compte> parEmail(String email) {
        return jdbc.sql("select * from compte where lower(email) = lower(?)").param(email).query(MAPPER).optional();
    }

    @Override
    public Optional<Compte> parId(Long id) {
        return jdbc.sql("select * from compte where id = ?").param(id).query(MAPPER).optional();
    }

    @Override
    public long creer(String email, String nom, Role role, String motDePasseHache) {
        return jdbc.sql("insert into compte (email, nom, role, mot_de_passe) values (?, ?, ?, ?) returning id")
                .params(email, nom, role.name(), motDePasseHache).query(Long.class).single();
    }

    @Override
    public void connexionReussie(Long id, Instant quand) {
        jdbc.sql("update compte set derniere_connexion = ? where id = ?").params(Timestamp.from(quand), id).update();
    }

    @Override
    public long nombre() {
        return jdbc.sql("select count(*) from compte").query(Long.class).single();
    }
}
