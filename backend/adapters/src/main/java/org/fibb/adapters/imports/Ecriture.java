package org.fibb.adapters.imports;

import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.contenus.Media;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Écritures en base communes aux imports (données du site, saison de démonstration). */
@Component
public class Ecriture {

    private final JdbcClient jdbc;
    private final JdbcTemplate template;
    private final Set<String> slugsEquipes = new HashSet<>();
    private final Set<String> slugsJoueurs = new HashSet<>();

    public Ecriture(JdbcClient jdbc, JdbcTemplate template) {
        this.jdbc = jdbc;
        this.template = template;
    }

    public void chargerSlugsExistants() {
        slugsEquipes.addAll(jdbc.sql("select slug from equipe").query(String.class).list());
        slugsJoueurs.addAll(jdbc.sql("select slug from joueur").query(String.class).list());
    }

    public void saison(String id, LocalDate debut, LocalDate fin, boolean courante) {
        jdbc.sql("insert into saison (id, libelle, date_debut, date_fin, courante) values (?, ?, ?, ?, ?) on conflict do nothing")
                .param(id).param("Saison " + id).param(debut).param(fin).param(courante).update();
    }

    public long club(String nom, String sigle, String ville, String logo, boolean demo, Long sourceId) {
        return inserer("insert into club (nom, sigle, ville, logo, demo, source_id) values (?, ?, ?, ?, ?, ?)",
                nom, sigle, ville, logo, demo, sourceId);
    }

    public long equipe(long clubId, String nom, String nomCourt, String genre, String logo, boolean demo, Long sourceId) {
        String slug = unique(Noms.slug(nom), slugsEquipes);
        return inserer("insert into equipe (club_id, nom, nom_court, genre, slug, logo, demo, source_id) values (?, ?, ?, ?, ?, ?, ?, ?)",
                clubId, nom, nomCourt, genre, slug, logo, demo, sourceId);
    }

    public long joueur(String nomComplet, String genre, Integer age, Integer taille, String poste, String photo, boolean demo) {
        String slug = unique(Noms.slug(nomComplet), slugsJoueurs);
        return inserer("insert into joueur (nom_complet, slug, genre, age, taille_cm, poste, nationalite, photo, demo) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                nomComplet, slug, genre, age, taille, poste, "Côte d'Ivoire", photo, demo);
    }

    public void competition(String id, String saison, String division, String genre, String nom, Integer journees,
                            int qualifies, boolean demo, Long sourceId) {
        jdbc.sql("insert into competition (id, saison_id, division, genre, nom, journees_prevues, qualifies_playoffs, demo, source_id) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?)")
                .params(id, saison, division, genre, nom, journees, qualifies, demo, sourceId).update();
    }

    public void participation(String competition, long equipe, String groupe) {
        jdbc.sql("insert into participation (competition_id, equipe_id, groupe) values (?, ?, ?) on conflict do nothing")
                .params(competition, equipe, groupe).update();
    }

    public void effectif(String competition, long equipe, long joueur, Integer numero) {
        jdbc.sql("insert into effectif (competition_id, equipe_id, joueur_id, numero) values (?, ?, ?, ?) on conflict do nothing")
                .params(competition, equipe, joueur, numero != null && numero >= 0 && numero <= 99 ? numero : null).update();
    }

    public void staff(String competition, long equipe, String nom, String fonction, String type) {
        jdbc.sql("insert into staff (competition_id, equipe_id, nom, fonction, type) values (?, ?, ?, ?, ?)")
                .params(competition, equipe, nom, fonction, type).update();
    }

    public long rencontre(String competition, String phase, Integer journee, String libelle, LocalDateTime date,
                          String salle, long domicile, long exterieur, String statut, Integer sd, Integer se,
                          Long forfait, boolean demo, Long sourceId) {
        return inserer("insert into rencontre (competition_id, phase, journee, libelle_phase, date_heure, salle, "
                        + "equipe_domicile_id, equipe_exterieur_id, statut, score_domicile, score_exterieur, forfait_equipe_id, "
                        + "demo, source_id) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                competition, phase, journee, libelle, date == null ? null : Timestamp.valueOf(date), salle, domicile,
                exterieur, statut, sd, se, forfait, demo, sourceId);
    }

    public void periodes(long rencontre, List<Periode> periodes) {
        template.batchUpdate("insert into periode (rencontre_id, numero, score_domicile, score_exterieur) values (?, ?, ?, ?)",
                periodes, periodes.size(), (ps, p) -> {
                    ps.setLong(1, rencontre);
                    ps.setInt(2, p.numero());
                    ps.setInt(3, p.domicile());
                    ps.setInt(4, p.exterieur());
                });
    }

    public void lignes(List<LigneStat> lignes) {
        template.batchUpdate("""
                        insert into ligne_stat (rencontre_id, equipe_id, joueur_id, titulaire, minutes, tirs2_reussis, tirs2_tentes,
                            tirs3_reussis, tirs3_tentes, lf_reussis, lf_tentes, rebonds_offensifs, rebonds_defensifs, passes,
                            balles_perdues, interceptions, contres, fautes, fautes_provoquees, plus_moins, points)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, lignes, 500, (ps, l) -> {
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

    public static String src(Media m) {
        return m == null ? null : m.src();
    }

    private long inserer(String sql, Object... params) {
        KeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql(sql).params(params).update(cle, "id");
        return cle.getKeyAs(Long.class);
    }

    private static String unique(String base, Set<String> pris) {
        String b = base.isBlank() ? "x" : base;
        String s = b;
        int n = 2;
        while (!pris.add(s)) {
            s = b + "-" + n++;
        }
        return s;
    }
}
