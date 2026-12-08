package org.fibb.adapters.imports;

import lombok.extern.slf4j.Slf4j;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Periode;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Import des championnats publiés sur fibb.basketball (data/competitions.json, produit par
 * scripts/scrape-competitions.mjs) : saisons 2021-2022 et 2022-2023 de N1 Hommes et Dames.
 * Les incohérences du site (tirs réussis supérieurs aux tentés, doublons) sont corrigées au passage et comptées.
 */
@Slf4j
@Component
public class ImportSite {

    private static final Pattern REUSSIS_TENTES = Pattern.compile("(\\d+)\\s*-\\s*(\\d+)");

    private final Ecriture ecriture;
    private final ObjectMapper json;

    /** Clé de nom (mots triés) + genre → id du joueur. Partagé avec la saison de démonstration. */
    final Map<String, Long> joueurs = new HashMap<>();
    /** id de l'équipe sur le site actuel → id en base. */
    final Map<Long, Long> equipes = new HashMap<>();
    /** sigle + genre → id d'équipe en base. */
    final Map<String, Long> equipesParSigle = new LinkedHashMap<>();
    /** Effectifs 2022-2023 (dernière saison publiée) : sigle + genre → joueurs avec numéro. */
    final Map<String, List<long[]>> derniersEffectifs = new HashMap<>();
    final Map<String, Long> clubsParSigle = new HashMap<>();
    final Map<Long, String> logosEquipes = new HashMap<>();
    int corrections;

    public ImportSite(Ecriture ecriture, ObjectMapper json) {
        this.ecriture = ecriture;
        this.json = json;
    }

    public void importer(Path fichier, Medias medias) {
        JsonNode racine = json.readTree(fichier.toFile());
        ecriture.saison("2021-2022", LocalDate.of(2021, 10, 1), LocalDate.of(2022, 7, 31), false);
        ecriture.saison("2022-2023", LocalDate.of(2022, 10, 1), LocalDate.of(2023, 7, 31), false);

        Map<Long, String> nomsComplets = new HashMap<>();
        for (JsonNode c : racine.get("competitions")) {
            for (JsonNode t : c.get("teams")) {
                if (t.hasNonNull("fullName")) {
                    nomsComplets.putIfAbsent(t.get("id").asLong(), t.get("fullName").asString());
                }
            }
        }
        Set<Long> utilisees = new HashSet<>();
        for (JsonNode c : racine.get("competitions")) {
            c.get("games").forEach(g -> {
                utilisees.add(g.get("homeTeamId").asLong());
                utilisees.add(g.get("awayTeamId").asLong());
            });
            c.get("rosters").properties().forEach(e -> utilisees.add(Long.parseLong(e.getKey())));
        }
        for (JsonNode t : racine.get("teams")) {
            long sourceId = t.get("id").asLong();
            if (!utilisees.contains(sourceId)) {
                continue;
            }
            String nom = t.get("name").asString();
            boolean dames = nom.endsWith(" Dames");
            String sigle = nom.replaceAll("\\s+(Hommes|Dames)$", "");
            String logo = Ecriture.src(medias.media(t.path("logo").asString(null)).orElse(null));
            String nomClub = nomsComplets.getOrDefault(sourceId, sigle);
            long club = clubsParSigle.computeIfAbsent(sigle,
                    s -> ecriture.club(nomClub.length() < 4 ? sigle : nomClub, s, null, logo, false, null));
            long equipe = ecriture.equipe(club, nom, sigle, dames ? "DAMES" : "HOMMES", logo, false, sourceId);
            equipes.put(sourceId, equipe);
            equipesParSigle.put(sigle + "|" + (dames ? "DAMES" : "HOMMES"), equipe);
            logosEquipes.put(equipe, logo);
        }

        for (JsonNode c : racine.get("competitions")) {
            importerCompetition(c);
        }
        log.info("Import du site : {} équipes, {} joueurs, {} corrections de données incohérentes",
                equipes.size(), joueurs.size(), corrections);
    }

    private void importerCompetition(JsonNode c) {
        String genre = "H".equals(c.get("gender").asString()) ? "HOMMES" : "DAMES";
        String saison = c.get("season").asString();
        String id = c.get("slug").asString() + "-" + saison;
        List<JsonNode> games = new ArrayList<>();
        c.get("games").forEach(games::add);
        boolean quarts = games.stream().anyMatch(g -> "QUART".equals(g.get("phase").asString()));
        boolean demis = games.stream().anyMatch(g -> "DEMI".equals(g.get("phase").asString()));
        int journees = games.stream().filter(g -> g.hasNonNull("round")).mapToInt(g -> g.get("round").asInt()).max().orElse(0);
        ecriture.competition(id, saison, c.get("level").asString(), genre, c.get("name").asString(),
                journees == 0 ? null : journees, quarts ? 8 : demis ? 4 : 0, false, c.get("id").asLong());

        Set<Long> participants = new LinkedHashSet<>();
        games.forEach(g -> {
            participants.add(g.get("homeTeamId").asLong());
            participants.add(g.get("awayTeamId").asLong());
        });
        c.get("rosters").properties().forEach(e -> participants.add(Long.parseLong(e.getKey())));
        participants.stream().filter(equipes::containsKey).forEach(t -> ecriture.participation(id, equipes.get(t), null));

        // Effectifs et staff
        c.get("rosters").properties().forEach(e -> {
            Long equipe = equipes.get(Long.parseLong(e.getKey()));
            if (equipe == null) {
                return;
            }
            List<long[]> effectif = new ArrayList<>();
            for (JsonNode p : e.getValue().get("players")) {
                String nom = p.get("name").asString();
                Integer numero = p.hasNonNull("number") ? p.get("number").asInt() : null;
                long joueur = joueur(nom, true, genre, p.hasNonNull("age") ? p.get("age").asInt() : null,
                        p.hasNonNull("height") ? p.get("height").asInt() : null,
                        p.hasNonNull("position") ? p.get("position").asString() : null);
                ecriture.effectif(id, equipe, joueur, numero);
                effectif.add(new long[]{joueur, numero == null ? -1 : numero});
            }
            if ("2022-2023".equals(saison)) {
                String sigle = equipesParSigle.entrySet().stream().filter(x -> x.getValue().equals(equipe))
                        .map(Map.Entry::getKey).findFirst().orElse(null);
                derniersEffectifs.put(sigle, effectif);
            }
            for (String type : List.of("staff", "admin")) {
                for (JsonNode s : e.getValue().path(type)) {
                    String nom = s.path("Nom & Prénoms").asString("").strip();
                    String fonction = s.path("Fonction").asString("").strip();
                    if (!nom.isEmpty() && !fonction.isEmpty()) {
                        ecriture.staff(id, equipe, Noms.capitaliserNomComplet(nom), fonction,
                                type.equals("staff") ? "TECHNIQUE" : "ADMINISTRATION");
                    }
                }
            }
        });

        // Matchs (le site contient des doublons : même date, mêmes équipes, même score)
        Set<String> vus = new HashSet<>();
        for (JsonNode g : games) {
            Long dom = equipes.get(g.get("homeTeamId").asLong());
            Long ext = equipes.get(g.get("awayTeamId").asLong());
            if (dom == null || ext == null) {
                continue;
            }
            Integer sd = g.hasNonNull("homeScore") ? g.get("homeScore").asInt() : null;
            Integer se = g.hasNonNull("awayScore") ? g.get("awayScore").asInt() : null;
            String cle = g.path("date").asString("") + dom + "-" + ext + "-" + sd + "-" + se;
            if (!vus.add(cle)) {
                corrections++;
                continue;
            }
            String phase = switch (g.get("phase").asString()) {
                case "SAISON_REGULIERE", "AUTRE" -> "SAISON_REGULIERE";
                default -> g.get("phase").asString();
            };
            Integer journee = g.hasNonNull("round") ? g.get("round").asInt() : null;
            String libelle = journee != null ? "Journée " + journee : g.path("label").asString(null);
            LocalDateTime date = g.hasNonNull("date") ? LocalDate.parse(g.get("date").asString())
                    .atTime(g.hasNonNull("time") ? LocalTime.parse(g.get("time").asString()) : LocalTime.of(18, 0)) : null;
            String statut = sd == null ? "PROGRAMME" : "TERMINE";
            Long forfait = null;
            if (sd != null && ((sd == 20 && se == 0) || (sd == 0 && se == 20) || g.path("forfeit").asBoolean(false))) {
                statut = "FORFAIT";
                forfait = sd > se ? ext : dom;
            }
            long rencontre = ecriture.rencontre(id, phase, journee, libelle, date, g.path("venue").asString(null), dom, ext,
                    statut, sd, se, forfait, false, g.get("id").asLong());
            JsonNode box = g.get("boxScore");
            if (box == null || box.isNull()) {
                continue;
            }
            List<Periode> periodes = new ArrayList<>();
            int n = 1;
            for (JsonNode q : box.path("quarters")) {
                periodes.add(new Periode(n++, q.get("home").asInt(), q.get("away").asInt()));
            }
            if (periodes.size() >= 4 && sd != null
                    && periodes.stream().mapToInt(Periode::domicile).sum() == sd
                    && periodes.stream().mapToInt(Periode::exterieur).sum() == se) {
                ecriture.periodes(rencontre, periodes);
            }
            List<LigneStat> lignes = new ArrayList<>();
            Set<Long> dejaVus = new HashSet<>();
            lignes(box.get("home"), rencontre, dom, genre, dejaVus, lignes);
            lignes(box.get("away"), rencontre, ext, genre, dejaVus, lignes);
            ecriture.lignes(lignes);
        }
    }

    private void lignes(JsonNode cote, long rencontre, long equipe, String genre, Set<Long> dejaVus, List<LigneStat> out) {
        if (cote == null || cote.isNull()) {
            return;
        }
        List<String> entetes = new ArrayList<>();
        cote.get("headers").forEach(h -> entetes.add(h.asString()));
        for (JsonNode r : cote.get("rows")) {
            List<String> cellules = new ArrayList<>();
            r.forEach(x -> cellules.add(x.asString()));
            String nom = cellules.get(0);
            if (nom.isBlank() || nom.toLowerCase().startsWith("total")) {
                continue;
            }
            boolean titulaire = nom.contains("*");
            long joueur = joueur(nom, false, genre, null, null, null);
            if (!dejaVus.add(joueur)) {
                corrections++;
                continue;
            }
            int[] t2 = reussisTentes(cellule(entetes, cellules, "2PTS"));
            int[] t3 = reussisTentes(cellule(entetes, cellules, "3PTS"));
            int[] lf = reussisTentes(cellule(entetes, cellules, "LF"));
            int fautes = entier(cellule(entetes, cellules, "F"));
            if (fautes > 5) {
                fautes = 5;
                corrections++;
            }
            int minutes = Math.min(entier(cellule(entetes, cellules, "Min")), 60);
            String pm = cellule(entetes, cellules, "+/-");
            out.add(new LigneStat(rencontre, equipe, joueur, titulaire, minutes, t2[0], t2[1], t3[0], t3[1], lf[0], lf[1],
                    entier(cellule(entetes, cellules, "RO")), entier(cellule(entetes, cellules, "RD")),
                    entier(cellule(entetes, cellules, "PD")), entier(cellule(entetes, cellules, "BP")),
                    entier(cellule(entetes, cellules, "IN")), entier(cellule(entetes, cellules, "Ctr")), fautes,
                    entier(cellule(entetes, cellules, "FP")), pm == null || pm.isBlank() ? null : entierSigne(pm)));
        }
    }

    /** Joueur existant (même nom, mêmes mots dans un autre ordre) ou nouveau. */
    long joueur(String nomSite, boolean nomDabord, String genre, Integer age, Integer taille, String poste) {
        String cle = Noms.cle(nomSite) + "|" + genre;
        Long id = joueurs.get(cle);
        if (id != null) {
            return id;
        }
        String affichage = nomDabord ? Noms.affichageNomDabord(nomSite) : Noms.affichageNomALaFin(nomSite);
        long nouveau = ecriture.joueur(affichage, genre, age != null && age >= 8 && age <= 70 ? age : null,
                taille != null && taille >= 120 && taille <= 240 ? taille : null, poste, null, false);
        joueurs.put(cle, nouveau);
        return nouveau;
    }

    private int[] reussisTentes(String cellule) {
        if (cellule == null) {
            return new int[]{0, 0};
        }
        Matcher m = REUSSIS_TENTES.matcher(cellule);
        if (!m.find()) {
            return new int[]{0, 0};
        }
        int reussis = Integer.parseInt(m.group(1));
        int tentes = Integer.parseInt(m.group(2));
        if (reussis > tentes) {
            corrections++;
            tentes = reussis;
        }
        return new int[]{reussis, tentes};
    }

    private static String cellule(List<String> entetes, List<String> cellules, String nom) {
        int i = entetes.indexOf(nom);
        return i < 0 || i >= cellules.size() ? null : cellules.get(i);
    }

    private static int entier(String s) {
        if (s == null) {
            return 0;
        }
        String v = s.replaceAll("[^0-9]", "");
        return v.isEmpty() ? 0 : Math.max(0, Integer.parseInt(v));
    }

    private static Integer entierSigne(String s) {
        String v = s.replaceAll("[^0-9-]", "");
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
