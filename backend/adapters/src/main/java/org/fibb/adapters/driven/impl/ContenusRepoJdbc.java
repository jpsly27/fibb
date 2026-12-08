package org.fibb.adapters.driven.impl;

import org.fibb.domain.models.commun.Page;
import org.fibb.domain.models.contenus.Actualite;
import org.fibb.domain.models.contenus.Album;
import org.fibb.domain.models.contenus.Bloc;
import org.fibb.domain.models.contenus.Evenement;
import org.fibb.domain.models.contenus.Media;
import org.fibb.domain.models.contenus.MembreOrganisation;
import org.fibb.domain.models.contenus.PageInstitutionnelle;
import org.fibb.domain.models.contenus.Selection;
import org.fibb.domain.models.contenus.Video;
import org.fibb.domain.models.referentiel.Genre;
import org.fibb.domain.ports.driven.ContenusRepo;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class ContenusRepoJdbc implements ContenusRepo {

    private static final TypeReference<List<Bloc>> BLOCS = new TypeReference<>() {
    };
    private static final TypeReference<List<String>> TEXTES = new TypeReference<>() {
    };

    private final JdbcClient jdbc;
    private final ObjectMapper json;

    public ContenusRepoJdbc(JdbcClient jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public Page<Actualite> actualites(int page, int taille, String etiquette, String rubrique) {
        String filtre = " where (cast(? as text) is null or etiquettes @> jsonb_build_array(cast(? as text)))"
                + " and (cast(? as text) is null or rubrique = ?)";
        long total = jdbc.sql("select count(*) from actualite" + filtre)
                .param(etiquette).param(etiquette).param(rubrique).param(rubrique)
                .query(Long.class).single();
        List<Actualite> elements = jdbc.sql("select * from actualite" + filtre + " order by publie_le desc, id desc limit ? offset ?")
                .param(etiquette).param(etiquette).param(rubrique).param(rubrique)
                .param(taille).param((long) page * taille)
                .query((rs, i) -> actualite(rs, false)).list();
        return new Page<>(elements, page, taille, total);
    }

    @Override
    public Optional<Actualite> actualite(String slug) {
        return jdbc.sql("select * from actualite where slug = ?").param(slug).query((rs, i) -> actualite(rs, true)).optional();
    }

    @Override
    public List<Actualite> rechercherActualites(String texte, int limite) {
        return jdbc.sql("select * from actualite where unaccent_simple(titre) like '%' || unaccent_simple(?) || '%' "
                        + "order by publie_le desc limit ?")
                .param(texte).param(limite).query((rs, i) -> actualite(rs, false)).list();
    }

    private Actualite actualite(ResultSet rs, boolean avecCorps) throws SQLException {
        return new Actualite(rs.getLong("id"), rs.getString("slug"), rs.getString("titre"), rs.getString("chapo"),
                media(rs, "image", "image_l", "image_h", "vignette"),
                avecCorps ? json.readValue(rs.getString("corps"), BLOCS) : List.of(),
                rs.getTimestamp("publie_le").toInstant(), json.readValue(rs.getString("etiquettes"), TEXTES),
                rs.getString("rubrique"), rs.getBoolean("demo"));
    }

    @Override
    public Page<Video> videos(int page, int taille) {
        long total = jdbc.sql("select count(*) from video").query(Long.class).single();
        List<Video> elements = jdbc.sql("select * from video order by publie_le desc limit ? offset ?")
                .param(taille).param((long) page * taille)
                .query((rs, i) -> new Video(rs.getLong("id"), rs.getString("slug"), rs.getString("titre"),
                        rs.getString("youtube_id"), rs.getString("description"),
                        media(rs, "vignette", "vignette_l", "vignette_h", null), rs.getTimestamp("publie_le").toInstant()))
                .list();
        return new Page<>(elements, page, taille, total);
    }

    @Override
    public List<Album> albums() {
        return jdbc.sql("""
                        select a.*, (select count(*) from photo p where p.album_id = a.id) as nombre,
                               p.src, p.largeur, p.hauteur, p.vignette
                        from album a left join photo p on p.album_id = a.id and p.ordre = 0
                        order by a.publie_le desc
                        """)
                .query((rs, i) -> new Album(rs.getLong("id"), rs.getString("slug"), rs.getString("titre"),
                        rs.getString("description"), rs.getTimestamp("publie_le").toInstant(), rs.getInt("nombre"),
                        media(rs, "src", "largeur", "hauteur", "vignette"), List.of()))
                .list();
    }

    @Override
    public Optional<Album> album(String slug) {
        return albums().stream().filter(a -> a.slug().equals(slug)).findFirst().map(a -> new Album(a.id(), a.slug(),
                a.titre(), a.description(), a.publieLe(), a.nombrePhotos(), a.couverture(),
                jdbc.sql("select * from photo where album_id = ? order by ordre").param(a.id())
                        .query((rs, i) -> media(rs, "src", "largeur", "hauteur", "vignette")).list()));
    }

    @Override
    public List<Selection> selections() {
        return jdbc.sql("select * from selection order by ordre").query((rs, i) -> selection(rs)).list().stream()
                .map(this::complete).toList();
    }

    @Override
    public Optional<Selection> selection(String id) {
        return jdbc.sql("select * from selection where id = ?").param(id).query((rs, i) -> selection(rs)).optional()
                .map(this::complete);
    }

    private Selection selection(ResultSet rs) throws SQLException {
        return new Selection(rs.getString("id"), Genre.valueOf(rs.getString("genre")), rs.getString("categorie"),
                rs.getString("nom"), rs.getString("surnom"), rs.getString("entraineur"), rs.getString("description"),
                rs.getInt("ordre"), rs.getBoolean("demo"), List.of(), List.of());
    }

    private Selection complete(Selection s) {
        List<Selection.JoueurSelection> joueurs = jdbc.sql("select * from selection_joueur where selection_id = ? order by ordre")
                .param(s.id())
                .query((rs, i) -> new Selection.JoueurSelection(rs.getString("nom"), (Integer) rs.getObject("numero"),
                        rs.getString("poste"), (Integer) rs.getObject("taille_cm"), (Integer) rs.getObject("age"),
                        rs.getString("club"), media(rs, "photo", "photo_l", "photo_h", null), rs.getBoolean("demo")))
                .list();
        List<Selection.MatchInternational> matchs = jdbc.sql("select * from match_international where selection_id = ? "
                        + "order by date_match desc")
                .param(s.id())
                .query((rs, i) -> new Selection.MatchInternational(rs.getLong("id"), rs.getString("competition"),
                        rs.getDate("date_match").toLocalDate(), rs.getString("lieu"), rs.getString("adversaire"),
                        (Integer) rs.getObject("score_civ"), (Integer) rs.getObject("score_adversaire"),
                        rs.getBoolean("domicile"), rs.getBoolean("demo")))
                .list();
        return new Selection(s.id(), s.genre(), s.categorie(), s.nom(), s.surnom(), s.entraineur(), s.description(),
                s.ordre(), s.demo(), joueurs, matchs);
    }

    @Override
    public List<Evenement> evenements() {
        return jdbc.sql("select * from evenement order by date_debut desc nulls last")
                .query((rs, i) -> evenement(rs)).list();
    }

    @Override
    public Optional<Evenement> evenement(String slug) {
        return jdbc.sql("select * from evenement where slug = ?").param(slug).query((rs, i) -> evenement(rs)).optional();
    }

    private Evenement evenement(ResultSet rs) throws SQLException {
        Date debut = rs.getDate("date_debut");
        Date fin = rs.getDate("date_fin");
        return new Evenement(rs.getLong("id"), rs.getString("slug"), rs.getString("titre"), rs.getString("type"),
                rs.getString("lieu"), rs.getString("ville"), debut == null ? null : debut.toLocalDate(),
                fin == null ? null : fin.toLocalDate(), rs.getString("resume"),
                json.readValue(rs.getString("description"), BLOCS), media(rs, "image", "image_l", "image_h", null),
                rs.getString("lien"), rs.getBoolean("demo"));
    }

    @Override
    public Optional<PageInstitutionnelle> page(String code) {
        return jdbc.sql("select * from page where code = ?").param(code)
                .query((rs, i) -> new PageInstitutionnelle(rs.getString("code"), rs.getString("titre"),
                        json.readValue(rs.getString("corps"), BLOCS), media(rs, "image", "image_l", "image_h", null)))
                .optional();
    }

    @Override
    public List<MembreOrganisation> organisation() {
        return jdbc.sql("select * from membre_organisation order by ordre")
                .query((rs, i) -> new MembreOrganisation(rs.getInt("ordre"), rs.getString("groupe"),
                        rs.getString("fonction"), rs.getString("nom")))
                .list();
    }

    private static Media media(ResultSet rs, String src, String l, String h, String vignette) throws SQLException {
        String s = rs.getString(src);
        if (s == null) {
            return null;
        }
        return new Media(s, (Integer) rs.getObject(l), (Integer) rs.getObject(h),
                vignette == null ? null : rs.getString(vignette));
    }
}
