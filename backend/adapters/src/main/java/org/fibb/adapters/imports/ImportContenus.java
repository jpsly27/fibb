package org.fibb.adapters.imports;

import lombok.extern.slf4j.Slf4j;
import org.fibb.domain.models.contenus.Bloc;
import org.fibb.domain.models.contenus.Media;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * Import des contenus éditoriaux de fibb.basketball (data/content.json, produit par scripts/scrape-content.mjs) :
 * actualités (classées par rubrique), FIBB TV, photothèque, sélection nationale, présentation de la fédération.
 * Le président et l'organisation viennent de la page Facebook de la FIBB (2026) : le site actuel montre encore
 * l'ancien comité directeur. Ajoute les sélections Dames et Jeunes et les événements, inventés ou non (« démo »).
 */
@Slf4j
@Component
public class ImportContenus {

    private final JdbcClient jdbc;
    private final ObjectMapper json;
    private final Set<String> slugs = new HashSet<>();

    /** Page Facebook de la FIBB, source des contenus de la saison 2026-2027 (le site actuel s'arrête en 2023). */
    private static final String FACEBOOK_FIBB = "https://www.facebook.com/fibbciv";

    /** Affiche officielle du Quai 54 Africa Streetball Championship (Abidjan, 29 décembre 2026), dans data/media. */
    private static final String AFFICHE_QUAI_54 = "news/quai54-africa-abidjan-2026.webp";

    public ImportContenus(JdbcClient jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public void importer(Path fichier, Medias medias, Map<String, Long> joueurs) {
        JsonNode racine = json.readTree(fichier.toFile());
        int actualites = 0;
        for (JsonNode n : racine.path("news")) {
            if (n.has("error") || !n.hasNonNull("title")) {
                continue;
            }
            actualite(n, medias);
            actualites++;
        }
        actualites += actualitesSaison2026(medias);
        for (JsonNode v : racine.path("videos")) {
            if (!v.hasNonNull("title")) {
                continue;
            }
            Media vignette = medias.media(v.path("thumb").asString(null)).orElse(null);
            jdbc.sql("insert into video (slug, titre, youtube_id, description, vignette, vignette_l, vignette_h, publie_le) "
                            + "values (?, ?, ?, ?, ?, ?, ?, ?)")
                    .params(slugUnique("video-" + v.path("slug").asString("")), v.get("title").asString(),
                            v.path("youtubeId").asString(null), tronquer(v.path("description").asString(null), 2000),
                            vignette == null ? null : vignette.src(), vignette == null ? null : vignette.largeur(),
                            vignette == null ? null : vignette.hauteur(), date(v))
                    .update();
        }
        for (JsonNode g : racine.path("galleries")) {
            long album = jdbc.sql("insert into album (slug, titre, description, publie_le) values (?, ?, ?, ?) returning id")
                    .params(slugUnique("album-" + g.path("slug").asString("")), g.get("title").asString(),
                            g.path("description").asString(null), date(g))
                    .query(Long.class).single();
            int ordre = 0;
            for (JsonNode p : g.path("photos")) {
                Media m = medias.media(p.asString()).orElse(null);
                if (m == null) {
                    continue;
                }
                jdbc.sql("insert into photo (album_id, ordre, src, largeur, hauteur, vignette) values (?, ?, ?, ?, ?, ?)")
                        .params(album, ordre++, m.src(), m.largeur(), m.hauteur(), m.vignette()).update();
            }
        }
        selections(racine, medias);
        pages(racine, medias);
        evenements(medias);
        photosJoueurs(racine, medias, joueurs);
        log.info("Contenus importés : {} actualités, {} vidéos, {} albums", actualites, racine.path("videos").size(),
                racine.path("galleries").size());
    }

    // ---------------------------------------------------------------- actualités

    private void actualite(JsonNode n, Medias medias) {
        String titre = n.get("title").asString().strip();
        List<Bloc> corps = blocs(n.path("body"));
        String rubrique = rubrique(titre + " " + corps.stream().limit(2).map(Bloc::texte).collect(Collectors.joining(" ")));
        Set<String> etiquettes = new LinkedHashSet<>();
        etiquettes.add(libelleRubrique(rubrique));
        n.path("tags").forEach(t -> etiquettes.add(t.asString()));
        motsCles(titre, etiquettes);
        Media image = medias.media(n.path("image").asString(null)).orElse(null);
        String chapo = corps.stream().filter(b -> b.type().equals("p")).map(Bloc::texte).findFirst().orElse(null);
        jdbc.sql("insert into actualite (slug, titre, chapo, image, image_l, image_h, vignette, corps, publie_le, etiquettes, "
                        + "rubrique, demo, source_url) values (?, ?, ?, ?, ?, ?, ?, cast(? as jsonb), ?, cast(? as jsonb), ?, false, ?)")
                .params(slugUnique(n.path("slug").asString(Noms.slug(titre))), titre, resume(chapo, 260),
                        image == null ? null : image.src(), image == null ? null : image.largeur(),
                        image == null ? null : image.hauteur(), image == null ? null : image.vignette(),
                        json.writeValueAsString(corps), date(n), json.writeValueAsString(etiquettes), rubrique,
                        n.path("sourceUrl").asString(null))
                .update();
    }

    /**
     * Actualités de la saison 2026-2027, réécrites d'après les publications de la page Facebook de la FIBB
     * (octobre–décembre 2026, pas plus ancien) : faits, scores et noms tels que publiés, rien d'inventé. Photos
     * d'archives du site actuel quand le sujet s'y prête (mêmes clubs), affiche officielle pour le Quai 54, sinon aucune. Les résultats de championnat
     * n'y figurent pas : ceux de la démo sont simulés.
     */
    private int actualitesSaison2026(Medias medias) {
        Media fba = imageActualite("%FBA réussit un doublé historique%");
        Media fbaSoa = imageActualite("%FBA surprend la SOA%");
        Media jca = imageActualite("%La JCA enchaîne un 4e succès%");
        Media elephants = imageActualite("%Parcours sans faute pour les Eléphants%");
        Media zouzoua = imageActualite("%Nisré Zouzoua : %");
        Media quai54 = medias.media(AFFICHE_QUAI_54).orElse(null);
        List<Runnable> articles = List.of(
                () -> actualiteFibb("2026-10-16T12:00:00Z", "FORMATION",
                        "FIBA Youth Camp Filles 2026 : Abidjan accueille les jeunes talents du continent",
                        "Du 15 au 18 octobre, le Palais des sports de Treichville accueille le FIBA Youth Camp Filles, ouvert "
                                + "par le ministre des Sports Adjé Metch Silas et le président de la FIBB Moussa Diarra.", null,
                        par("Organisé par FIBA, le camp réunit de jeunes joueuses africaines prometteuses autour d'entraîneurs et "
                                + "d'experts : les faire progresser, suivre leur évolution et créer des liens sur et en dehors du "
                                + "terrain, avant l'Afrobasket U16 filles."),
                        cite("« Ce genre de camp est toujours le bienvenu pour renforcer le développement des jeunes et surtout "
                                + "du basket féminin. […] La FIBB sera toujours prête à apporter son soutien. »"),
                        par("Moussa Diarra, président de la FIBB."),
                        inter("Des clinics pour les entraîneurs ivoiriens"),
                        par("En marge du camp, FIBA et la Direction technique nationale ont proposé des clinics aux entraîneurs "
                                + "ivoiriens, du 16 au 18 octobre au Hall 1 du Palais des sports, avec l'instructeur FIBA Joe "
                                + "Touomou, l'Espagnole Isabel Fernandez, entraîneuse de la sélection d'Espagne filles, et le DTN "
                                + "Naoufal Uariachi.")),
                () -> actualiteFibb("2026-11-01T12:00:00Z", "CHAMPIONNAT",
                        "Supercoupe GL Dem Aly Justin : la JCA et FBA ouvrent la saison par un titre",
                        "Pour la première édition de la Supercoupe, le 31 octobre au Dôme du Palais des sports, la JCA a battu "
                                + "ASA après prolongation (76-73) et FBA s'est imposée face à SOA (63-53).", fbaSoa,
                        par("Chez les hommes, les Kings de la JCA et les Vikings d'ASA n'ont pas pu se départager dans le temps "
                                + "réglementaire (60-60). La JCA a fait la différence en prolongation pour l'emporter 76-73. "
                                + "Ben Konaté, MVP de la finale, termine avec 11 points, 10 rebonds et 2 contres."),
                        par("Chez les dames, les Gladiators de FBA ont dominé les Sodjas de SOA 63-53. Rokia Doumbia, MVP, a "
                                + "compilé 13 points, 7 rebonds et 6 passes décisives."),
                        inter("Un hommage au GL Dem Aly Justin"),
                        par("La Supercoupe porte désormais le nom du GL Dem Aly Justin, grande figure du basket ivoirien disparue "
                                + "le 31 juillet 2026. Une cérémonie en sa mémoire a précédé les finales, en présence de "
                                + "personnalités politiques, sportives et militaires.")),
                () -> actualiteFibb("2026-11-08T12:00:00Z", "3X3",
                        "JOJ Dakar 2026 : les Éléphanteaux du 3x3 en quarts de finale",
                        "Battus d'entrée par l'Allemagne, les garçons de la sélection 3x3 se sont repris face aux Îles Salomon "
                                + "(21-6) pour rejoindre les quarts de finale des Jeux olympiques de la jeunesse.", null,
                        par("Le 7 novembre, en ouverture de la poule A, les joueurs de coach Mian Ange ont tenu tête à "
                                + "l'Allemagne jusqu'au bout (12-12, puis 14-14) avant de s'incliner 19-16."),
                        par("Obligés de gagner leur deuxième match, Adja Paul et ses partenaires ont largement battu les Îles "
                                + "Salomon, 21-6, et poursuivent l'aventure en quarts de finale.")),
                () -> actualiteFibb("2026-11-09T12:00:00Z", "WBLA",
                        "WBLA 2026 : FBA qualifiée pour Le Caire sans perdre un match",
                        "Championne de la zone 3 au Liberia, FBA a remporté ses cinq matchs de qualification et disputera la "
                                + "phase finale de la Women's Basketball League Africa, du 11 au 20 décembre au Caire.", fba,
                        par("Du 4 au 8 novembre, au gymnase SKD de Monrovia, six équipes se disputaient deux places pour la "
                                + "phase finale. Les Gladiators de la présidente Safiatou Traoré, coachées par Benga Lemou, ont "
                                + "réalisé un sans-faute :"),
                        puce("FBA 75-52 Énergie (Bénin)"),
                        puce("FBA 55-54 First Bank (Nigeria)"),
                        puce("FBA 112-51 Flames (Liberia)"),
                        puce("FBA 104-35 D-Rockas"),
                        puce("FBA 77-59 MFM Queens (Nigeria)"),
                        par("La qualification était acquise dès le quatrième match, face à D-Rockas, le 7 novembre.")),
                () -> actualiteFibb("2026-11-15T20:00:00Z", "BAL",
                        "Elite 16 : la JCA Kings qualifiée pour la BAL 2027",
                        "À domicile, au Dôme du Palais des sports, la JCA Kings a atteint la finale de l'Elite 16 Division Ouest "
                                + "et décroche sa place pour la phase finale de la Basketball Africa League 2027.", jca,
                        par("Invaincue en poule A (72-58 contre l'Avenir du Rail, 89-84 contre les Spintex Knights, 80-66 contre "
                                + "le Stade Malien), la JCA a ensuite écarté Nadi Staoueli en demi-finale, 73-63."),
                        par("Battus 92-80 par Al Ittihad en finale, les Kings du président Adam Cissé terminent avec quatre "
                                + "victoires en cinq matchs : les deux finalistes sont qualifiés pour la BAL 2027."),
                        par("Huit clubs de la Division Ouest étaient réunis à Abidjan du 9 au 15 novembre ; le championnat "
                                + "national a fait une pause pendant la compétition.")),
                () -> actualiteFibb("2026-11-18T12:00:00Z", "FEDERATION",
                        "Ordre du mérite sportif : le basket ivoirien à l'honneur",
                        "Le 17 novembre, à l'Hôtel des Armées, le ministre des Sports Adjé Metch Silas a honoré le Dr Alphonse "
                                + "Bilé et élevé sept figures du basket ivoirien au grade de chevalier de l'Ordre du mérite "
                                + "sportif.", null,
                        par("Premier Ivoirien entré au FIBA Hall of Fame (promotion 2025), le Dr Alphonse Bilé a été champion "
                                + "d'Afrique comme capitaine des Éléphants en 1981, puis comme entraîneur de la sélection en 1985. "
                                + "Il a présidé la FIBB de 1994 à 2004 avant de devenir directeur exécutif et secrétaire général "
                                + "de FIBA Afrique."),
                        inter("Les sept chevaliers"),
                        puce("Siaka Coulibaly, président de DC Arrow"),
                        puce("Rémi Ouattara, président d'Africa Basket"),
                        puce("Mohamed Lakiss, ancien médecin de l'équipe nationale et de l'ASEC"),
                        puce("Julien Farran, directeur exécutif de FIBA"),
                        puce("Charles Boly, président de Voltaire"),
                        puce("Olivier Tea, directeur technique national adjoint"),
                        puce("Malick Daho, ancien joueur, ancien entraîneur et journaliste"),
                        par("Les récipiendaires ont salué l'implication de la FIBB et de son président Moussa Diarra dans la "
                                + "redynamisation du basket ivoirien.")),
                () -> actualiteFibb("2026-11-28T12:00:00Z", "SELECTIONS",
                        "Sélections nationales : les staffs techniques pour 2027 dévoilés",
                        "Le 27 novembre, en conférence de presse au Palais des sports, le président Moussa Diarra a présenté les "
                                + "entraîneurs des équipes nationales pour 2027 : de la continuité, quelques changements et plus "
                                + "de femmes dans l'encadrement.", elephants,
                        inter("Seniors"),
                        puce("Hommes : Miguel Hoyo (Baskonia, Espagne), assisté de Pablo Aubiun et de Stéphane Konaté "
                                + "(Hypersonics)"),
                        puce("Dames : Christelle N'garsanet (États-Unis), qui conduira les Éléphantes à l'Afrobasket 2027, "
                                + "assistée de Benga Lemou (FBA) et d'Ousmane Sidibé (ASA)"),
                        puce("AfroCan 2027 : Eloi Ngardinga (Azur), assisté de Jean-Jacques Hallage (CBA)"),
                        inter("Jeunes"),
                        puce("U19 garçons, qualifiés pour la Coupe du monde 2027 : Stéphane Konaté, assisté de Michael Toti "
                                + "(Cergy-Pontoise)"),
                        puce("U18 garçons, champions d'Afrique 2026 : Stéphane Konaté et Eloi Ngardinga"),
                        puce("U18 filles : Ousmane Sidibé, assisté de Solange Ebonji (FBA)"),
                        puce("U16 garçons, champions d'Afrique 2025 : Anderson Affi (ABC) et Roland Kouassi Blé (SOA), "
                                + "reconduits"),
                        puce("U16 filles : Blaise Amalabian (CBA) et Mariama Kouyaté (ABC)"),
                        puce("U13 garçons et filles : Marc Koffi (ABI Snipers), assisté de Wassiu Adebissi et de Bernadette "
                                + "Aboagye"),
                        par("La FIBB lance aussi un pôle de développement individuel des joueurs, sous la supervision de la "
                                + "Direction technique nationale, pour accompagner la progression des jeunes.")),
                () -> actualiteFibb("2026-12-01T12:00:00Z", "BAL",
                        "BAL 2027 : Nisré Zouzoua qualifié avec DAR City",
                        "Le meneur des Éléphants a qualifié DAR City (Tanzanie) pour la phase finale de la Basketball Africa "
                                + "League 2027, deuxième de l'Elite 16 de la Division Est derrière les Patriotes du Soudan du "
                                + "Sud.", zouzoua,
                        par("Après l'Elite 16 de la Division Ouest à Abidjan, la Division Est se jouait fin novembre. DAR City "
                                + "s'est inclinée en finale face aux Patriotes (111-99), mais les deux finalistes sont qualifiés."),
                        par("Revenu à DAR City après un passage au RSSB Tigers, vainqueur de la BAL 2026, Nisré Zouzoua a été "
                                + "le joueur le mieux évalué de son équipe sur l'ensemble des éliminatoires : 139 points, "
                                + "22 rebonds et 26 passes décisives en 7 matchs."),
                        par("Une forme qui tombe bien avant la dernière fenêtre de qualification pour la Coupe du monde 2027, "
                                + "en février.")),
                () -> actualiteFibb("2026-12-04T12:00:00Z", "FEDERATION",
                        "La FIBB désignée meilleure fédération sportive 2026",
                        "Le 27 novembre, au Palm Club d'Abidjan, l'Amicale des supporters de Côte d'Ivoire (ASCI) a distingué "
                                + "la FIBB lors de la première édition de sa cérémonie de récompenses.", null,
                        par("Cette distinction récompense une année riche : titres de champion d'Afrique U16 garçons en 2025 et "
                                + "U18 garçons en 2026, championnats nationaux étalés sur sept mois et alignés sur le calendrier "
                                + "international, arbitrage vidéo en Ligue d'Or, grands événements accueillis à Abidjan et "
                                + "sélections de plus en plus présentes sur la scène internationale."),
                        par("Elle salue les efforts du président Moussa Diarra et de son comité directeur pour redynamiser le "
                                + "basket ivoirien. Le prix a été reçu par Zana Coulibaly, responsable des compétitions de la "
                                + "FIBB.")),
                () -> actualiteFibb("2026-12-07T10:00:00Z", "FEDERATION",
                        "Quai 54 : le célèbre tournoi de streetball à Abidjan le 29 décembre",
                        "Pour la première fois en Afrique, le Quai 54 pose ses paniers à Abidjan, au Centre Ivoiro-Coréen "
                                + "Alassane Ouattara d'Adjamé.", quai54,
                        par("Les meilleures équipes et de nombreux artistes du continent sont attendus pour cette fête du basket "
                                + "de rue, créée à Paris en 2002 par Hammadoun Sidibé et qui s'y joue chaque été."),
                        par("Entrée libre sur présentation d'un jeton d'invitation, dans la limite des places disponibles.")),
                () -> actualiteFibb("2026-12-07T18:00:00Z", "WBLA",
                        "WBLA 2026 : FBA connaît ses adversaires",
                        "Tirée au sort le 7 décembre, FBA retrouvera Al Ahly (Égypte), tenant du titre, CNSS (Congo) et les "
                                + "Bravehearts (Malawi) en poule A de la phase finale, du 11 au 20 décembre au Caire.", fba,
                        par("Chaque équipe affronte les trois autres de sa poule. Les deux premiers de chaque groupe et les deux "
                                + "meilleurs troisièmes, départagés à la différence de points, jouent les quarts de finale."),
                        par("Les matchs se joueront au Prince Abdullah Al-Faisal Sports Hall, pour la quatrième édition de la "
                                + "Women's Basketball League Africa.")));
        articles.forEach(Runnable::run);
        return articles.size();
    }

    private void actualiteFibb(String quand, String rubrique, String titre, String chapo, Media image, Bloc... corps) {
        Set<String> etiquettes = new LinkedHashSet<>();
        etiquettes.add(libelleRubrique(rubrique));
        motsCles(titre, etiquettes);
        jdbc.sql("insert into actualite (slug, titre, chapo, image, image_l, image_h, vignette, corps, publie_le, etiquettes, "
                        + "rubrique, demo, source_url) values (?, ?, ?, ?, ?, ?, ?, cast(? as jsonb), ?, cast(? as jsonb), ?, false, ?)")
                .params(slugUnique(titre), titre, chapo, image == null ? null : image.src(),
                        image == null ? null : image.largeur(), image == null ? null : image.hauteur(),
                        image == null ? null : image.vignette(),
                        json.writeValueAsString(List.of(corps)), Timestamp.from(Instant.parse(quand)),
                        json.writeValueAsString(etiquettes), rubrique, FACEBOOK_FIBB)
                .update();
    }

    private static Bloc par(String texte) {
        return new Bloc("p", texte);
    }

    private static Bloc inter(String texte) {
        return new Bloc("h", texte);
    }

    private static Bloc puce(String texte) {
        return new Bloc("li", texte);
    }

    private static Bloc cite(String texte) {
        return new Bloc("quote", texte);
    }

    static String rubrique(String texte) {
        String t = Noms.sansAccents(texte).toLowerCase(Locale.ROOT);
        if (t.matches("(?s).*\\bbal\\b.*|.*elite 16.*")) {
            return "BAL";
        }
        if (t.matches("(?s).*\\b3x3\\b.*")) {
            return "3X3";
        }
        if (t.matches("(?s).*(elephant|selection|afrobasket|world cup|coupe du monde|el\\.cm|natxo|mondial|fenetre).*")) {
            return "SELECTIONS";
        }
        if (t.matches("(?s).*(\\bn1\\b|championnat|journee|finale|play-?off|tournoi des elites|interligues).*")) {
            return "CHAMPIONNAT";
        }
        if (t.matches("(?s).*(coach|arbitre|formation|stage|clinic|camp |ecole|otm).*")) {
            return "FORMATION";
        }
        return "FEDERATION";
    }

    static String libelleRubrique(String r) {
        return switch (r) {
            case "BAL" -> "BAL";
            case "3X3" -> "3x3";
            case "SELECTIONS" -> "Sélections";
            case "CHAMPIONNAT" -> "Championnat";
            case "FORMATION" -> "Formation";
            case "WBLA" -> "WBLA";
            default -> "Fédération";
        };
    }

    private static void motsCles(String titre, Set<String> etiquettes) {
        String t = Noms.sansAccents(titre).toLowerCase(Locale.ROOT);
        if (t.contains("dame") || t.contains("feminin")) {
            etiquettes.add("Dames");
        }
        if (t.contains("abc")) {
            etiquettes.add("ABC");
        }
        if (t.contains("ligue")) {
            etiquettes.add("Ligues");
        }
    }

    private List<Bloc> blocs(JsonNode corps) {
        List<Bloc> blocs = new ArrayList<>();
        for (JsonNode b : corps) {
            String texte = b.path("text").asString("").strip();
            if (!texte.isEmpty()) {
                blocs.add(new Bloc(b.path("type").asString("p"), texte));
            }
        }
        return blocs;
    }

    // ---------------------------------------------------------------- sélections

    private void selections(JsonNode racine, Medias medias) {
        // Staffs 2027 présentés par la FIBB le 27 novembre 2026 (page Facebook fibbciv)
        selection("seniors-hommes", "HOMMES", "SENIORS", "Sélection nationale Seniors Hommes", "Les Éléphants",
                "Miguel Hoyo",
                "L'équipe nationale masculine, dirigée depuis novembre 2026 par l'Espagnol Miguel Hoyo, assisté de Pablo "
                        + "Aubiun et de Stéphane Konaté. Prochain rendez-vous : la dernière fenêtre de qualification pour "
                        + "la Coupe du monde FIBA 2027, en février. Liste ci-dessous : la dernière publiée sur le site actuel "
                        + "de la FIBB.",
                1, false);
        int ordre = 0;
        for (JsonNode t : racine.path("nationalTeams")) {
            if (!"H".equals(t.path("gender").asString())) {
                continue;
            }
            for (JsonNode p : t.path("players")) {
                Media photo = medias.media(p.path("photo").asString(null)).orElse(null);
                jdbc.sql("insert into selection_joueur (selection_id, ordre, nom, numero, poste, taille_cm, age, club, photo, "
                                + "photo_l, photo_h, demo) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, false)")
                        .params("seniors-hommes", ordre++, Noms.affichageNomALaFin(p.get("name").asString()),
                                p.hasNonNull("number") ? p.get("number").asInt() : null, p.path("position").asString(null),
                                p.hasNonNull("height") ? p.get("height").asInt() : null,
                                p.hasNonNull("age") ? p.get("age").asInt() : null, p.path("club").asString(null),
                                photo == null ? null : photo.src(), photo == null ? null : photo.largeur(),
                                photo == null ? null : photo.hauteur())
                        .update();
            }
        }
        // Résultats publiés sur FIBB TV (dates de la fenêtre d'août 2022, à confirmer)
        String qualifs = "Qualifications Coupe du monde FIBA 2023 — fenêtre d'Abidjan";
        matchInternational("seniors-hommes", qualifs, LocalDate.of(2022, 8, 26), "Abidjan", "Nigeria", 78, 66, true, false);
        matchInternational("seniors-hommes", qualifs, LocalDate.of(2022, 8, 27), "Abidjan", "Ouganda", 91, 80, false, false);
        matchInternational("seniors-hommes", qualifs, LocalDate.of(2022, 8, 28), "Abidjan", "Cap-Vert", 77, 69, true, false);

        selection("seniors-dames", "DAMES", "SENIORS", "Sélection nationale Seniors Dames", "Les Éléphantes",
                "Christelle N'garsanet",
                "L'équipe nationale féminine, qui disputera l'Afrobasket 2027 avec Christelle N'garsanet, assistée de "
                        + "Benga Lemou et d'Ousmane Sidibé. Liste de joueuses de démonstration, à remplacer par la liste "
                        + "officielle.", 2, true);
        matchInternational("seniors-dames", "Qualifications FIBA Women's AfroBasket 2023", LocalDate.of(2023, 7, 5),
                null, "Guinée", 98, 46, false, false);
        Random r = new Random(18);
        selectionDemo("u19-hommes", "HOMMES", "U19", "Sélection nationale U19 Hommes", "Stéphane Konaté",
                "Qualifiée pour la Coupe du monde U19 2027. Assistant : Michael Toti.", 3, r);
        selectionDemo("u18-hommes", "HOMMES", "U18", "Sélection nationale U18 Hommes",
                "Stéphane Konaté et Eloi Ngardinga", "Championne d'Afrique U18 en 2026.", 4, r);
        selectionDemo("u18-dames", "DAMES", "U18", "Sélection nationale U18 Dames", "Ousmane Sidibé",
                "Assistante : Solange Ebonji.", 5, r);
        selectionDemo("u16-hommes", "HOMMES", "U16", "Sélection nationale U16 Hommes",
                "Anderson Affi et Roland Kouassi Blé", "Championne d'Afrique U16 en 2025, staff reconduit pour 2027.", 6, r);
        selectionDemo("u16-dames", "DAMES", "U16", "Sélection nationale U16 Dames",
                "Blaise Amalabian et Mariama Kouyaté", null, 7, r);
        remplirDemo("seniors-dames", "DAMES", 24, 32, r);
    }

    private void selection(String id, String genre, String categorie, String nom, String surnom, String entraineur,
                           String description, int ordre, boolean demo) {
        jdbc.sql("insert into selection (id, genre, categorie, nom, surnom, entraineur, description, ordre, demo) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?)")
                .params(id, genre, categorie, nom, surnom, entraineur, description, ordre, demo).update();
    }

    private void selectionDemo(String id, String genre, String categorie, String nom, String entraineur,
                               String presentation, int ordre, Random r) {
        String liste = "Liste de démonstration : la liste officielle sera publiée après le prochain stage de détection.";
        selection(id, genre, categorie, nom, null, entraineur, presentation == null ? liste : presentation + " " + liste,
                ordre, true);
        int age = switch (categorie) {
            case "U19" -> 18;
            case "U18" -> 17;
            default -> 15;
        };
        remplirDemo(id, genre, age - 1, age, r);
    }

    private void remplirDemo(String id, String genre, int ageMin, int ageMax, Random r) {
        String[] prenoms = genre.equals("DAMES")
                ? new String[]{"Aya", "Akissi", "Mariam", "Awa", "Grâce", "Prisca", "Estelle", "Inès", "Ruth", "Esther", "Sarah", "Fatou"}
                : new String[]{"Koffi", "Moussa", "Ibrahim", "Junior", "Christ", "Ange", "Yannick", "Karim", "Elie", "Josué", "Steve", "Ismaël"};
        String[] noms = {"KOUAKOU", "DIALLO", "OUEDRAOGO", "KAMARA", "SYLLA", "N'DRI", "GBANÉ", "YAPI", "AKÉ", "BLÉ", "KOUTOUAN", "SORO"};
        String[] postes = {"Meneur", "Arrière", "Ailier", "Ailier fort", "Pivot"};
        String[] clubs = {"ABC", "JCA", "SOA", "ASA", "CSA T", "AZUR", "FBA", "GSPM", "NCA", "ABI SNIPERS"};
        Set<Integer> numeros = new HashSet<>();
        for (int i = 0; i < 12; i++) {
            int numero;
            do {
                numero = 4 + r.nextInt(12);
            } while (!numeros.add(numero) && numeros.size() < 12);
            String poste = postes[i % postes.length];
            int taille = (genre.equals("DAMES") ? 168 : 182) + 5 * (i % 5) + r.nextInt(6);
            jdbc.sql("insert into selection_joueur (selection_id, ordre, nom, numero, poste, taille_cm, age, club, demo) "
                            + "values (?, ?, ?, ?, ?, ?, ?, ?, true)")
                    .params(id, i, prenoms[(i * 5 + r.nextInt(3)) % prenoms.length] + " " + noms[(i * 7 + r.nextInt(4)) % noms.length],
                            numero, poste, taille, ageMin + r.nextInt(ageMax - ageMin + 1), clubs[r.nextInt(clubs.length)])
                    .update();
        }
    }

    private void matchInternational(String selection, String competition, LocalDate date, String lieu, String adversaire,
                                    int civ, int adv, boolean domicile, boolean demo) {
        jdbc.sql("insert into match_international (selection_id, competition, date_match, lieu, adversaire, score_civ, "
                        + "score_adversaire, domicile, demo) values (?, ?, ?, ?, ?, ?, ?, ?, ?)")
                .params(selection, competition, date, lieu, adversaire, civ, adv, domicile, demo).update();
    }

    // ---------------------------------------------------------------- pages et organisation

    private void pages(JsonNode racine, Medias medias) {
        JsonNode pages = racine.path("pages");
        // Le site actuel nomme encore l'ancien président (« Mahama Coulibaly en est le président depuis janvier 2020. »).
        page("presentation", "Présentation de la FIBB", pages.path("presentation"), medias,
                texte -> texte.replaceAll("Mahama Coulibaly en est le président[^.]*\\.", "Elle est présidée par Moussa Diarra."));
        JsonNode contact = racine.path("contact");
        List<Bloc> coordonnees = List.of(new Bloc("p", contact.path("address").asString("")),
                new Bloc("p", contact.path("phone").asString("")), new Bloc("p", contact.path("email").asString("")));
        jdbc.sql("insert into page (code, titre, corps) values ('contact', 'Contact', cast(? as jsonb))")
                .param(json.writeValueAsString(coordonnees)).update();
        president();
        organisation();
    }

    /**
     * Le président élu, Moussa Diarra : faits et citation tirés des publications de la FIBB (octobre–novembre 2026).
     * Le « Mot du président » du site actuel est celui de son prédécesseur : à remplacer par un texte de lui.
     */
    private void president() {
        List<Bloc> corps = List.of(
                new Bloc("p", "Moussa Diarra est le président de la Fédération ivoirienne de basket-ball. Avec son comité "
                        + "directeur, il porte la redynamisation du basket ivoirien : des championnats nationaux sur sept mois, "
                        + "alignés sur le calendrier international, l'arbitrage vidéo en Ligue d'Or, et des sélections jeunes "
                        + "championnes d'Afrique (U16 garçons en 2025, U18 garçons en 2026)."),
                new Bloc("p", "Le 27 novembre 2026, la FIBB a été désignée meilleure fédération sportive de l'année lors de la "
                        + "première cérémonie de distinction de l'Amicale des supporters de Côte d'Ivoire (ASCI)."),
                new Bloc("quote", "« Ce genre de camp est toujours le bienvenu pour renforcer le développement des jeunes et "
                        + "surtout du basket féminin. […] La FIBB sera toujours prête à apporter son soutien. »"),
                new Bloc("p", "Moussa Diarra, à l'ouverture du FIBA Youth Camp Filles, Palais des sports de Treichville, "
                        + "le 16 octobre 2026."));
        jdbc.sql("insert into page (code, titre, corps) values ('mot-du-president', 'Le président', cast(? as jsonb))")
                .param(json.writeValueAsString(corps)).update();
    }

    /** Membres cités dans les publications de la FIBB (saison 2026-2027) : liste à compléter avec la fédération. */
    private void organisation() {
        int ordre = 0;
        membre(++ordre, "COMITE_DIRECTEUR", "Président", "DIARRA Moussa");
        membre(++ordre, "COMITE_DIRECTEUR", "Vice-président", "M. CISSÉ");
        membre(++ordre, "COMITE_DIRECTEUR", "Vice-présidente", "TRAORÉ Safiatou");
        membre(++ordre, "COMITE_DIRECTEUR", "Membre du comité directeur", "LEMOU Benga");
        membre(++ordre, "DIRECTION_TECHNIQUE", "Directeur technique national", "UARIACHI Naoufal");
        membre(++ordre, "DIRECTION_TECHNIQUE", "Directeur technique national adjoint", "TEA Olivier");
        membre(++ordre, "DIRECTION_TECHNIQUE", "Responsable du 3x3", "KOFFI Marc");
        membre(++ordre, "DIRECTION_TECHNIQUE", "Responsable des compétitions", "COULIBALY Zana");
    }

    private void membre(int ordre, String groupe, String fonction, String nom) {
        jdbc.sql("insert into membre_organisation (ordre, groupe, fonction, nom) values (?, ?, ?, ?)")
                .params(ordre, groupe, fonction.strip(), nom.strip().replaceAll("[\\s.]+$", "")).update();
    }

    private void page(String code, String titre, JsonNode page, Medias medias, UnaryOperator<String> correction) {
        List<Bloc> corps = blocs(page.path("body")).stream().map(b -> new Bloc(b.type(), correction.apply(b.texte()))).toList();
        // Le titre est souvent répété en tête du texte
        if (!corps.isEmpty() && corps.get(0).texte().equalsIgnoreCase(titre)) {
            corps = corps.subList(1, corps.size());
        }
        // Paragraphe d'accroche repris mot pour mot au début du suivant (page « Présentation ») : on garde le suivant.
        List<Bloc> sansDoublon = new ArrayList<>();
        for (int i = 0; i < corps.size(); i++) {
            String texte = corps.get(i).texte();
            int fin = texte.indexOf(". ");
            String premiere = fin < 0 ? texte : texte.substring(0, fin + 1);
            boolean repris = i + 1 < corps.size() && premiere.length() > 40 && corps.get(i + 1).texte().startsWith(premiere);
            if (!repris) {
                sansDoublon.add(corps.get(i));
            }
        }
        corps = sansDoublon;
        Media image = null;
        for (JsonNode i : page.path("images")) {
            // Boutons de partage et icônes du thème de l'ancien site
            if (i.asString("").matches("(?i).*(share_save|addtoany|icon|picto).*")) {
                continue;
            }
            image = medias.media(i.asString()).orElse(null);
            if (image != null) {
                break;
            }
        }
        jdbc.sql("insert into page (code, titre, corps, image, image_l, image_h) values (?, ?, cast(? as jsonb), ?, ?, ?)")
                .params(code, titre, json.writeValueAsString(corps), image == null ? null : image.src(),
                        image == null ? null : image.largeur(), image == null ? null : image.hauteur())
                .update();
    }

    // ---------------------------------------------------------------- événements

    private void evenements(Medias medias) {
        Media imageBal = imageActualite("%BAL 2024-Elite 16 : Les 12 commandos%");
        Media imageQualifs = imageActualite("%Eléphants présélectionnés%");
        Media image3x3 = imageActualite("%3X3 dame%");
        Media imageFinale = imageActualite("%3è Journée%");
        evenement("bal-2024-elite-16-zone-ouest", "BAL 2024 — Elite 16, Zone Ouest", "BAL", "Yaoundé", "Yaoundé (Cameroun)",
                null, null, "L'ABC, champion de Côte d'Ivoire, représente le pays à l'Elite 16 de la Basketball Africa League.",
                List.of(new Bloc("p", "Retrouvez les articles publiés par la FIBB sur le parcours de l'ABC dans la rubrique BAL.")),
                imageBal, "https://thebal.com", false);
        evenement("fenetre-abidjan-coupe-du-monde-2023", "Fenêtre de qualification à la Coupe du monde FIBA 2023",
                "INTERNATIONAL", "Palais des sports de Treichville", "Abidjan", LocalDate.of(2022, 8, 26), LocalDate.of(2022, 8, 28),
                "Les Éléphants battent le Nigeria, l'Ouganda et le Cap-Vert à domicile et se qualifient pour le Mondial 2023.",
                List.of(new Bloc("p", "Côte d'Ivoire 78-66 Nigeria, Ouganda 80-91 Côte d'Ivoire, Côte d'Ivoire 77-69 Cap-Vert.")),
                imageQualifs, null, false);
        evenementsSaison2026(medias);
        evenement("open-3x3-abidjan-2027", "Open 3x3 d'Abidjan", "TROIS_X_TROIS", "Esplanade du Plateau", "Abidjan",
                LocalDate.of(2027, 3, 13), LocalDate.of(2027, 3, 14),
                "Événement de démonstration : tournoi 3x3 ouvert aux équipes hommes, dames et jeunes.",
                List.of(new Bloc("p", "Inscriptions des équipes en ligne, résultats en direct sur le site.")),
                image3x3, null, true);
        evenement("finales-n1-2027", "Finales de la Ligue d'Or 2027", "NATIONAL", "Palais des sports de Treichville",
                "Abidjan", LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13),
                "Événement de démonstration : les finales du championnat, au meilleur des trois matchs.",
                List.of(new Bloc("p", "Le tableau final se complète au fil des playoffs, série après série.")),
                imageFinale, null, true);
    }

    /**
     * Vrais événements de la saison 2026-2027, relevés sur la page Facebook de la FIBB (facebook.com/fibbciv,
     * publications d'octobre à décembre 2026). Scores d'équipes seulement, tels que publiés.
     */
    private void evenementsSaison2026(Medias medias) {
        evenement("road-to-bal-2027-elite-16-abidjan", "Road to BAL 2027 — Elite 16, Division Ouest", "BAL",
                "Dôme du Palais des sports de Treichville", "Abidjan", LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 15),
                "À domicile, la JCA Kings va jusqu'en finale et se qualifie pour la phase finale de la Basketball Africa League 2027.",
                List.of(new Bloc("p", "Huit clubs de la Division Ouest se sont disputé à Abidjan les deux places qualificatives "
                                + "pour la phase finale de la BAL 2027 : JCA Kings (Côte d'Ivoire), Al Ittihad (Libye), Spintex "
                                + "Knights (Ghana), Sofas Nabaya (Guinée), Nadi Staoueli (Algérie), Avenir du Rail (Congo), "
                                + "Espoir BC (Gabon) et Stade Malien (Mali)."),
                        new Bloc("h", "Le parcours de la JCA Kings"),
                        new Bloc("li", "Poule A : JCA Kings 72-58 Avenir du Rail"),
                        new Bloc("li", "Poule A : Spintex Knights 84-89 JCA Kings"),
                        new Bloc("li", "Poule A : JCA Kings 80-66 Stade Malien (1re place de la poule)"),
                        new Bloc("li", "Demi-finale : JCA Kings 73-63 Nadi Staoueli"),
                        new Bloc("li", "Finale : JCA Kings 80-92 Al Ittihad"),
                        new Bloc("p", "Quatre victoires en cinq matchs : finalistes, la JCA Kings et Al Ittihad décrochent leur "
                                + "billet pour la phase finale de la BAL 2027.")),
                imageActualite("%La JCA enchaîne un 4e succès%"), "https://thebal.com", false);
        evenement("wbla-2026-le-caire", "WBLA 2026 — phase finale", "INTERNATIONAL", "Prince Abdullah Al-Faisal Sports Hall",
                "Le Caire (Égypte)", LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 20),
                "FBA, championne de Côte d'Ivoire, dispute la 4e édition de la FIBA Women's Basketball League Africa.",
                List.of(new Bloc("p", "Poule A : FBA, Al Ahly (Égypte, tenant du titre), CNSS (Congo) et Bravehearts (Malawi). "
                                + "Chaque équipe affronte les trois autres de sa poule ; les deux premières de chaque poule et "
                                + "les deux meilleures troisièmes jouent les quarts de finale."),
                        new Bloc("h", "Cinq victoires en cinq matchs pour se qualifier"),
                        new Bloc("p", "Éliminatoires de la zone 3, du 4 au 8 novembre 2026 au gymnase SKD de Monrovia (Liberia) :"),
                        new Bloc("li", "FBA 75-52 Énergie (Bénin)"),
                        new Bloc("li", "FBA 55-54 First Bank (Nigeria)"),
                        new Bloc("li", "FBA 112-51 Flames (Liberia)"),
                        new Bloc("li", "FBA 104-35 D-Rockas"),
                        new Bloc("li", "FBA 77-59 MFM Queens (Nigeria)")),
                imageActualite("%FBA réussit un doublé historique%"), null, false);
        evenement("quai-54-abidjan-2026", "Quai 54 Abidjan", "INTERNATIONAL", "Centre Ivoiro-Coréen Alassane Ouattara, Adjamé",
                "Abidjan", LocalDate.of(2026, 12, 29), LocalDate.of(2026, 12, 29),
                "Le plus célèbre tournoi de streetball au monde fait étape à Abidjan : une première en Afrique.",
                List.of(new Bloc("p", "Première édition du Quai 54 Africa Streetball Championship : les meilleures équipes "
                                + "et de nombreux artistes du continent sont attendus au Centre Ivoiro-Coréen d'Adjamé."),
                        new Bloc("p", "Entrée libre sur présentation d'un jeton d'invitation, dans la limite des places disponibles."),
                        new Bloc("p", "Créé en 2002 par Hammadoun Sidibé, le Quai 54 se joue chaque été à Paris.")),
                medias.media(AFFICHE_QUAI_54).orElse(null), null, false);
    }

    /** Image (et ses dimensions) de la plus récente actualité importée dont le titre correspond au motif. */
    private Media imageActualite(String motif) {
        return jdbc.sql("select image, image_l, image_h, vignette from actualite where titre ilike ? and image is not null "
                        + "order by publie_le desc limit 1")
                .param(motif)
                .query((rs, i) -> new Media(rs.getString("image"), rs.getObject("image_l", Integer.class),
                        rs.getObject("image_h", Integer.class), rs.getString("vignette")))
                .optional().orElse(null);
    }

    private void evenement(String slug, String titre, String type, String lieu, String ville, LocalDate debut, LocalDate fin,
                           String resume, List<Bloc> description, Media image, String lien, boolean demo) {
        jdbc.sql("insert into evenement (slug, titre, type, lieu, ville, date_debut, date_fin, resume, description, image, "
                        + "image_l, image_h, lien, demo) values (?, ?, ?, ?, ?, ?, ?, ?, cast(? as jsonb), ?, ?, ?, ?, ?)")
                .params(slug, titre, type, lieu, ville, debut, fin, resume, json.writeValueAsString(description),
                        image == null ? null : image.src(), image == null ? null : image.largeur(),
                        image == null ? null : image.hauteur(), lien, demo)
                .update();
    }

    // ---------------------------------------------------------------- photos de joueurs

    /**
     * Photos de joueurs de la page d'accueil, rapprochées par le nom affiché à côté (« JEAN PHILIPPE DEGNI ALIA ROBC
     * Hommes | #5 20.0 »), à défaut par le nom du fichier (« players-photos/MOHAMED%20OUATTARA.JPG?itok=… », parfois
     * mal orthographié).
     */
    private void photosJoueurs(JsonNode racine, Medias medias, Map<String, Long> joueurs) {
        Set<Long> rattaches = new HashSet<>();
        for (JsonNode p : racine.path("home").path("playerPhotos")) {
            Media m = medias.media(p.path("file").asString(null)).orElse(null);
            if (m == null) {
                continue;
            }
            String chemin = p.path("src").asString("").replaceAll("[?#].*$", "");
            String fichier = URLDecoder.decode(chemin.substring(chemin.lastIndexOf('/') + 1), StandardCharsets.UTF_8);
            Set<String> motsFichier = mots(fichier.replaceAll("\\.[A-Za-z]+$", ""));
            String contexte = p.path("context").asString("");
            Set<String> motsContexte = mots(contexte.split("\\|")[0]);
            String genre = contexte.contains("Dames") ? "DAMES" : contexte.contains("Hommes") ? "HOMMES" : null;
            List<Long> parContexte = new ArrayList<>();
            List<Long> parFichier = new ArrayList<>();
            for (Map.Entry<String, Long> e : joueurs.entrySet()) {
                String[] cle = e.getKey().split("\\|");
                Set<String> nom = new HashSet<>(Arrays.asList(cle[0].split(" ")));
                if (nom.size() < 2 || genre != null && !genre.equals(cle[1])) {
                    continue;
                }
                if (motsContexte.containsAll(nom)) {
                    parContexte.add(e.getValue());
                } else if (motsFichier.size() >= 2 && nom.containsAll(motsFichier)) {
                    parFichier.add(e.getValue());
                }
            }
            // Nom complet trouvé à côté de la photo, sinon nom du fichier s'il ne désigne qu'un joueur.
            List<Long> retenus = !parContexte.isEmpty() ? parContexte : parFichier;
            if (retenus.size() == 1) {
                jdbc.sql("update joueur set photo = ? where id = ?").params(m.src(), retenus.get(0)).update();
                rattaches.add(retenus.get(0));
            }
        }
        log.info("{} photos de joueurs rattachées", rattaches.size());
    }

    private static Set<String> mots(String texte) {
        return Arrays.stream(Noms.sansAccents(texte).toUpperCase(Locale.ROOT).split("[^A-Z]+"))
                .filter(m -> m.length() > 1 && !Set.of("PHOTO", "PHOTOS", "JOUEURS").contains(m))
                .collect(Collectors.toSet());
    }

    // ---------------------------------------------------------------- utilitaires

    private String slugUnique(String base) {
        String b = Noms.slug(base);
        if (b.length() > 100) {
            b = b.substring(0, 100).replaceAll("-[^-]*$", "");
        }
        String s = b;
        int i = 2;
        while (!slugs.add(s)) {
            s = b + "-" + i++;
        }
        return s;
    }

    private static Timestamp date(JsonNode n) {
        String d = n.path("date").asString(null);
        return Timestamp.from(d == null ? Instant.parse("2020-01-01T00:00:00Z") : Instant.parse(d.replace("+00:00", "Z")));
    }

    private static String resume(String texte, int max) {
        if (texte == null || texte.length() <= max) {
            return texte;
        }
        String coupe = texte.substring(0, max);
        return coupe.substring(0, Math.max(coupe.lastIndexOf(' '), max / 2)) + "…";
    }

    private static String tronquer(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
