package org.fibb.adapters.driven.impl;

import org.fibb.domain.models.referentiel.Equipe;
import org.fibb.domain.models.referentiel.Genre;
import org.fibb.domain.models.referentiel.Joueur;
import org.fibb.domain.models.referentiel.Saison;
import org.fibb.domain.ports.driven.ReferentielRepo;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class ReferentielRepoJdbc implements ReferentielRepo {

    static final String EQUIPE = """
            select e.id, e.club_id, e.nom, e.nom_court, c.nom as nom_club, c.ville, e.genre, e.slug,
                   coalesce(e.logo, c.logo) as logo, e.demo
            from equipe e join club c on c.id = e.club_id
            """;
    static final String JOUEUR = """
            select id, nom_complet, slug, genre, date_naissance, age, taille_cm, poste, nationalite, photo, demo
            from joueur
            """;

    static final RowMapper<Equipe> EQUIPE_MAPPER = (rs, i) -> new Equipe(rs.getLong("id"), rs.getLong("club_id"),
            rs.getString("nom"), rs.getString("nom_court"), rs.getString("nom_club"), rs.getString("ville"),
            Genre.valueOf(rs.getString("genre")), rs.getString("slug"), rs.getString("logo"), rs.getBoolean("demo"));

    static final RowMapper<Joueur> JOUEUR_MAPPER = (rs, i) -> {
        Date naissance = rs.getDate("date_naissance");
        return new Joueur(rs.getLong("id"), rs.getString("nom_complet"), rs.getString("slug"),
                Genre.valueOf(rs.getString("genre")), naissance == null ? null : naissance.toLocalDate(),
                (Integer) rs.getObject("age"), (Integer) rs.getObject("taille_cm"), rs.getString("poste"),
                rs.getString("nationalite"), rs.getString("photo"), rs.getBoolean("demo"));
    };

    private final JdbcClient jdbc;

    public ReferentielRepoJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Saison> saisons() {
        return jdbc.sql("select * from saison order by id desc")
                .query((rs, i) -> new Saison(rs.getString("id"), rs.getString("libelle"),
                        rs.getDate("date_debut").toLocalDate(), rs.getDate("date_fin").toLocalDate(),
                        rs.getBoolean("courante")))
                .list();
    }

    @Override
    public Optional<Saison> saisonCourante() {
        return saisons().stream().filter(Saison::courante).findFirst();
    }

    @Override
    public Optional<Equipe> equipe(Long id) {
        return jdbc.sql(EQUIPE + " where e.id = ?").param(id).query(EQUIPE_MAPPER).optional();
    }

    @Override
    public Optional<Equipe> equipeParSlug(String slug) {
        return jdbc.sql(EQUIPE + " where e.slug = ?").param(slug).query(EQUIPE_MAPPER).optional();
    }

    @Override
    public Map<Long, Equipe> equipes(Collection<Long> ids) {
        Map<Long, Equipe> m = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return m;
        }
        jdbc.sql(EQUIPE + " where e.id = any(?)").param(ids.toArray(Long[]::new)).query(EQUIPE_MAPPER).list()
                .forEach(e -> m.put(e.id(), e));
        return m;
    }

    @Override
    public Optional<Joueur> joueur(Long id) {
        return jdbc.sql(JOUEUR + " where id = ?").param(id).query(JOUEUR_MAPPER).optional();
    }

    @Override
    public Optional<Joueur> joueurParSlug(String slug) {
        return jdbc.sql(JOUEUR + " where slug = ?").param(slug).query(JOUEUR_MAPPER).optional();
    }

    @Override
    public Map<Long, Joueur> joueurs(Collection<Long> ids) {
        Map<Long, Joueur> m = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return m;
        }
        jdbc.sql(JOUEUR + " where id = any(?)").param(ids.toArray(Long[]::new)).query(JOUEUR_MAPPER).list()
                .forEach(j -> m.put(j.id(), j));
        return m;
    }

    @Override
    public List<Joueur> rechercherJoueurs(String texte, int limite) {
        return jdbc.sql(JOUEUR + " where unaccent_simple(nom_complet) like '%' || unaccent_simple(?) || '%' "
                        + "order by demo, nom_complet limit ?")
                .param(texte).param(limite).query(JOUEUR_MAPPER).list();
    }

    @Override
    public List<Equipe> rechercherEquipes(String texte, int limite) {
        return jdbc.sql(EQUIPE + " where unaccent_simple(e.nom || ' ' || c.nom) like '%' || unaccent_simple(?) || '%' "
                        + "order by e.demo, e.nom limit ?")
                .param(texte).param(limite).query(EQUIPE_MAPPER).list();
    }

    @Override
    public long nombreClubs() {
        return jdbc.sql("select count(*) from club").query(Long.class).single();
    }

    @Override
    public long nombreJoueurs() {
        return jdbc.sql("select count(*) from joueur").query(Long.class).single();
    }
}
