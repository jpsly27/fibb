package org.fibb.adapters.imports;

import lombok.extern.slf4j.Slf4j;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.competitions.StatutMatch;
import org.fibb.domain.models.saisie.ActionJournal;
import org.fibb.domain.models.saisie.Brouillon;
import org.fibb.domain.models.saisie.EntreeJournal;
import org.fibb.domain.models.saisie.SaisieFeuille;
import org.fibb.domain.ports.driven.JournalRepo;
import org.fibb.domain.ports.driven.SaisieRepo;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Saison 2026-2027 de DÉMONSTRATION, sur la structure réelle relevée sur la page Facebook de la FIBB (octobre à
 * décembre 2026) : Ligue d'Or (N1), Ligue d'Argent (N2), Ligue de Bronze (N3) en Hommes et Dames, Ligue de Platine
 * (N4, Hommes seulement), championnat Espoirs garçons et filles. Les équipes engagées, les lieux et les dates de
 * reprise sont ceux annoncés par la FIBB. En Ligue d'Or (six premières journées) et en Ligue de Bronze (quatre
 * journées Hommes, 2e et 3e journées Dames), le calendrier et les scores sont les vrais (publiés par la FIBB jusqu'au
 * 13 déc. 2026) ; ailleurs, et pour la suite de ces ligues, les résultats sont simulés. Ligues d'Or et d'Argent : les
 * affiches de toutes les journées sont celles du programme officiel ({@link ProgrammesOfficiels}), sans ses dates (le
 * document n'en donne pas) : les dates des journées à venir restent celles de la démo. Les feuilles de match sont
 * toujours simulées (points = score, quarts-temps = score) et marquées demo = true : complètes en Ligue d'Or (FIBA
 * LiveStats, 200 minutes par équipe), réduites aux points de chaque joueur ailleurs, comme la feuille remplie à la
 * main. Les joueurs sont fictifs, aucune performance inventée n'est attribuée à un vrai joueur. Graine fixe : la même saison est générée à chaque import.
 * <p>
 * Le dernier week-end avant la date du jour montre le travail du lundi au back-office : la Ligue d'Or et la Ligue
 * de Bronze sont saisies (scores publiés par la FIBB, dont des forfaits et un match reporté) ; dans chaque autre
 * championnat, un match attend en brouillon (celui de la Ligue d'Argent Hommes contient une faute de frappe que les
 * contrôles bloquent) et les autres sont à saisir.
 */
@Slf4j
@Component
public class SaisonDemo {

    public static final String SAISON = "2026-2027";

    private static final String[] PRENOMS_H = {"Koffi", "Kouadio", "Yao", "Kouassi", "Konan", "Aboubacar", "Moussa",
            "Ibrahim", "Souleymane", "Seydou", "Mamadou", "Adama", "Lassina", "Arouna", "Bakary", "Didier", "Jean-Marc",
            "Serge", "Hervé", "Franck", "Wilfried", "Cédric", "Ange", "Christ", "Emmanuel", "Romaric", "Yannick",
            "Fabrice", "Marius", "Désiré", "Gervais", "Ismaël", "Karim", "Brahima", "Siaka", "Zié", "Dramane",
            "Jean-Luc", "Steve", "Kévin", "Olivier", "Patrick", "Ulrich", "Josué", "Daniel", "Elie", "Junior"};
    private static final String[] PRENOMS_F = {"Aya", "Affoué", "Akissi", "Adjoua", "Amenan", "Ahou", "Mariam",
            "Fatoumata", "Aminata", "Awa", "Kadidja", "Salimata", "Djeneba", "Ramatou", "Grâce", "Prisca", "Nadège",
            "Laetitia", "Christelle", "Bénédicte", "Estelle", "Sandrine", "Rachelle", "Murielle", "Carine", "Inès",
            "Océane", "Ruth", "Marie-Paule", "Ange-Lydie", "Esther", "Sarah", "Victoire", "Josiane", "Annick"};
    private static final String[] NOMS = {"KOUASSI", "KONÉ", "TRAORÉ", "COULIBALY", "DIABATÉ", "BAMBA", "KONATÉ",
            "KOUAMÉ", "YAO", "N'GUESSAN", "KOUADIO", "KOFFI", "AKA", "ASSI", "DOSSO", "FOFANA", "CISSÉ", "TOURÉ",
            "SANGARÉ", "DOUMBIA", "DIOMANDÉ", "BAKAYOKO", "KAMAGATÉ", "SILUÉ", "YÉO", "TUO", "KOUA", "GNAHORÉ", "ZADI",
            "DJÉDJÉ", "SÉKA", "EHOUMAN", "ANOH", "AMON", "BROU", "KACOU", "LOUKOU", "TANO", "KRA", "ETTIEN", "GNAGNE",
            "ADOU", "BONI", "DAGO", "GUEU", "TAPÉ", "KIPRÉ", "DIGBEU", "LAGO", "DADIÉ", "OKOU", "AHIBO", "N'DRI"};
    private static final String[] POSTES = {"Meneur", "Arrière", "Ailier", "Ailier fort", "Pivot"};

    // ---------------------------------------------------------------- engagés 2026-2027 (page Facebook de la FIBB)

    /** Équipe engagée : sigle tel que l'affiche la FIBB, force relative (null : tirée au hasard). */
    record Engage(String sigle, Double force) {
    }

    private static Engage e(String sigle, double force) {
        return new Engage(sigle, force);
    }

    private static List<Engage> engages(String... sigles) {
        return Arrays.stream(sigles).map(s -> new Engage(s, null)).toList();
    }

    /** Ligue d'Or Hommes : les 12 engagés ; forces (suite simulée de la saison) calées sur le classement réel. */
    private static final List<Engage> OR_HOMMES = List.of(e("JCA", 1.18), e("HYPERSONICS", 1.16), e("ASA", 1.10),
            e("ABC", 1.10), e("AZUR", 1.04), e("SOA", 1.0), e("ABI SNIPERS", 0.98), e("CBA", 0.93), e("FUSION", 0.92),
            e("GLOBAL", 0.9), e("INJS", 0.9), e("WARRIORS", 0.86));
    /** Ligue d'Or Dames : les 8 engagées, en aller-retour-aller (21 journées). */
    private static final List<Engage> OR_DAMES = List.of(e("FBA", 1.2), e("ABC", 1.18), e("SOA", 1.08), e("NCA", 0.98),
            e("DIGITAL", 0.9), e("CSA T", 0.9), e("GSPM", 0.88), e("INJS", 0.86));
    /**
     * Ligue d'Argent : engagés du programme officiel (poule unique, aller simple), 16 équipes Hommes et 12 Dames,
     * comme au programme de la 3e journée publié sur Facebook.
     */
    private static final List<Engage> ARGENT_HOMMES = engages("IBAA", "ST BERNARD", "RBB", "RISING STARS", "GSPM",
            "ESPOIRS", "P GROUND", "OBC", "TEAM A6", "AUC", "DC ARROW", "PHÉNIX", "BBC T", "IVESTP", "BAT", "BKC");
    private static final List<Engage> ARGENT_DAMES = engages("WARRIORS", "VOLTAIRE", "DC ARROW", "NBA", "UE3A",
            "AC TIGERS", "NATIONAL", "BETHANY BC", "DON BOSCO", "UA", "INDENIE", "U16/17");
    /** Ligue de Bronze : résultats du 6 déc. 2026 (3e journée Hommes, 2e journée Dames). */
    /** Ligue de Bronze Hommes : les 16 engagés ; forces (suite simulée) calées sur le classement après 4 journées. */
    private static final List<Engage> BRONZE_HOMMES = List.of(e("ASEA", 1.15), e("CIFB", 1.0), e("YOUNGSONICS", 1.12),
            e("AFRICA", 0.82), e("UE3A", 0.93), e("JBC", 0.87), e("COMPASSION", 0.9), e("OBCA", 1.1), e("BBC2P", 0.95),
            e("AEC", 1.0), e("MBBC", 1.15), e("CO DESCARTES", 0.88), e("DON BOSCO", 0.95), e("YOP 4 PANIERS", 1.12),
            e("CYBOC", 1.08), e("MBA", 0.88));
    /** Ligue de Bronze Dames : les 8 engagées ; forces calées sur les 2e et 3e journées. */
    private static final List<Engage> BRONZE_DAMES = List.of(e("OBC", 1.0), e("ASEA", 1.12), e("ASCAB", 1.08),
            e("CITADELLE", 0.85), e("BBC T", 1.12), e("YOUNG BC", 0.85), e("CYBOC", 0.92), e("BEACH BASKET", 0.8));
    /** Ligue de Platine : 1re et 3e journées (13 équipes, une exempte à chaque journée). */
    private static final List<Engage> PLATINE_HOMMES = engages("OCN BOUAKÉ", "KATIOLA", "ASSAOUFOUÉ", "NBA", "EBC",
            "ASCAB", "BEACH BASKET", "ACCB", "3PZ", "ATHLETIC", "AC TIGERS", "VICTORY", "ABBC");
    /** Championnat Espoirs : 1re et 2e journées garçons, 1re journée filles. */
    private static final List<Engage> ESPOIRS_HOMMES = engages("JCA", "GSPM", "BKC", "FUSION", "GBC", "IVESTP",
            "P GROUND", "U16", "OBC", "ASA", "BBC T", "BAT", "HYPERSONICS", "WARRIORS", "AZUR", "AUC", "INJS", "RBB",
            "GLOBAL", "ABC", "CBA", "ABI SNIPERS", "ST BERNARD", "DC ARROW");
    private static final List<Engage> ESPOIRS_DAMES = List.of(e("INJS", 1.0), e("UA", 0.9), e("UE3A", 0.98),
            e("NCA", 1.0), e("CSA T", 1.08), e("VOLTAIRE", 0.86), e("FBA", 1.04), e("SOA", 1.1));

    /**
     * Match publié par la FIBB ; score null : résultat pas encore publié. {@code forfaitDe} : sigle de l'équipe
     * déclarée forfait (score 20-0, règlement FIBA) ; {@code reporte} : match reporté sans nouvelle date ;
     * {@code simule} : journée jouée mais non publiée, affiche et résultat de démonstration.
     */
    record Reel(int journee, LocalDateTime date, String domicile, Integer scoreDomicile, Integer scoreExterieur,
                String exterieur, String forfaitDe, boolean reporte, boolean simule) {
    }

    private static Reel reel(int journee, String date, String domicile, Integer sd, Integer se, String exterieur) {
        return new Reel(journee, LocalDateTime.parse(date), domicile, sd, se, exterieur, null, false, false);
    }

    private static Reel forfait(int journee, String date, String domicile, String exterieur, String forfaitDe) {
        boolean domicileForfait = forfaitDe.equals(domicile);
        return new Reel(journee, LocalDateTime.parse(date), domicile, domicileForfait ? 0 : 20, domicileForfait ? 20 : 0,
                exterieur, forfaitDe, false, false);
    }

    private static Reel reporte(int journee, String date, String domicile, String exterieur) {
        return new Reel(journee, LocalDateTime.parse(date), domicile, null, null, exterieur, null, true, false);
    }

    private static Reel simule(int journee, String date, String domicile, String exterieur) {
        return new Reel(journee, LocalDateTime.parse(date), domicile, null, null, exterieur, null, false, true);
    }

    /**
     * Ligue d'Or Hommes, journées 1 à 6 (page Facebook de la FIBB : résultats match par match et récapitulatifs des
     * journées). Heures : celles du programme quand la FIBB les donne (5e et 6e journées), sinon heures de démo.
     */
    private static final List<Reel> OR_HOMMES_REELS = List.of(
            reel(1, "2026-11-01T13:00", "CBA", 66, 75, "SOA"),
            reel(1, "2026-11-01T15:00", "FUSION", 66, 48, "WARRIORS"),
            reel(1, "2026-11-01T17:00", "ABC", 68, 47, "ABI SNIPERS"),
            reel(1, "2026-11-01T19:00", "HYPERSONICS", 53, 47, "AZUR"),
            reel(1, "2026-11-04T18:00", "ASA", 90, 57, "GLOBAL"),
            reel(1, "2026-11-04T20:00", "INJS", 51, 75, "JCA"),
            reel(2, "2026-11-15T11:00", "GLOBAL", 74, 53, "INJS"),
            reel(2, "2026-11-15T13:00", "ABI SNIPERS", 59, 81, "HYPERSONICS"),
            reel(2, "2026-11-15T15:00", "AZUR", 92, 59, "WARRIORS"),
            reel(2, "2026-11-15T17:00", "ASA", 66, 60, "ABC"),
            reel(2, "2026-11-19T19:00", "SOA", 59, 49, "FUSION"),
            reel(2, "2026-11-25T19:00", "JCA", 60, 51, "CBA"),
            reel(3, "2026-11-21T15:00", "HYPERSONICS", 69, 58, "ASA"),
            reel(3, "2026-11-21T17:00", "WARRIORS", 44, 81, "ABI SNIPERS"),
            reel(3, "2026-11-22T13:00", "FUSION", 61, 84, "AZUR"),
            reel(3, "2026-11-22T15:00", "INJS", 46, 90, "ABC"),
            reel(3, "2026-11-22T17:00", "JCA", 89, 55, "SOA"),
            reel(3, "2026-11-22T19:00", "CBA", 84, 48, "GLOBAL"),
            reel(4, "2026-11-28T13:00", "GLOBAL", 55, 60, "SOA"),
            reel(4, "2026-11-28T15:00", "JCA", 56, 51, "FUSION"),
            reel(4, "2026-11-28T17:00", "ABC", 73, 56, "CBA"),
            reel(4, "2026-11-29T13:00", "ASA", 95, 56, "WARRIORS"),
            reel(4, "2026-11-29T15:00", "INJS", 62, 67, "HYPERSONICS"),
            reel(4, "2026-11-29T17:00", "ABI SNIPERS", 53, 54, "AZUR"),
            reel(5, "2026-12-06T09:00", "WARRIORS", 50, 59, "INJS"),
            reel(5, "2026-12-06T11:00", "JCA", 72, 43, "GLOBAL"),
            reel(5, "2026-12-06T13:00", "FUSION", 56, 69, "ABI SNIPERS"),
            reel(5, "2026-12-06T15:00", "CBA", 42, 56, "HYPERSONICS"),
            reel(5, "2026-12-06T17:00", "SOA", 65, 69, "ABC"),
            reel(5, "2026-12-06T19:00", "AZUR", 62, 77, "ASA"),
            reel(6, "2026-12-12T15:30", "INJS", 54, 69, "AZUR"),
            reel(6, "2026-12-12T17:30", "ASA", 77, 48, "ABI SNIPERS"),
            reel(6, "2026-12-12T19:30", "HYPERSONICS", 73, 67, "SOA"),
            reel(6, "2026-12-13T13:30", "CBA", 79, 56, "WARRIORS"),
            reel(6, "2026-12-13T15:30", "GLOBAL", 51, 76, "FUSION"),
            reel(6, "2026-12-13T17:30", "ABC", 59, 58, "JCA"));
    /**
     * Ligue d'Or Dames, journées 1 à 6 (page Facebook de la FIBB). 6e journée : NCA gagne par forfait de GSPM ;
     * FBA-ABC reporté (FBA dispute la WBLA en Égypte), heure de démo.
     */
    private static final List<Reel> OR_DAMES_REELS = List.of(
            reel(1, "2026-11-01T09:00", "DIGITAL", 49, 85, "NCA"),
            reel(1, "2026-11-01T11:00", "INJS", 47, 56, "CSA T"),
            reel(1, "2026-11-04T16:00", "ABC", 79, 45, "SOA"),
            reel(1, "2026-11-19T17:00", "FBA", 117, 37, "GSPM"),
            reel(2, "2026-11-14T11:00", "CSA T", 43, 57, "DIGITAL"),
            reel(2, "2026-11-14T13:00", "SOA", 103, 50, "GSPM"),
            reel(2, "2026-11-14T15:00", "INJS", 38, 83, "FBA"),
            reel(2, "2026-11-14T17:00", "NCA", 27, 54, "ABC"),
            reel(3, "2026-11-21T11:00", "NCA", 59, 45, "CSA T"),
            reel(3, "2026-11-21T13:00", "SOA", 64, 43, "INJS"),
            reel(3, "2026-11-22T09:00", "ABC", 115, 40, "GSPM"),
            reel(3, "2026-11-22T11:00", "DIGITAL", 49, 111, "FBA"),
            reel(4, "2026-11-28T09:00", "DIGITAL", 51, 74, "SOA"),
            reel(4, "2026-11-28T11:00", "CSA T", 15, 89, "ABC"),
            reel(4, "2026-11-29T09:00", "INJS", 47, 50, "GSPM"),
            reel(4, "2026-11-29T11:00", "FBA", 87, 36, "NCA"),
            reel(5, "2026-12-02T13:00", "CSA T", 36, 109, "FBA"),
            reel(5, "2026-12-02T15:00", "NCA", 45, 63, "SOA"),
            reel(5, "2026-12-02T17:00", "GSPM", 70, 74, "DIGITAL"),
            reel(5, "2026-12-02T19:00", "ABC", 55, 34, "INJS"),
            reel(6, "2026-12-12T11:30", "SOA", 62, 33, "CSA T"),
            reel(6, "2026-12-12T13:30", "DIGITAL", 38, 61, "INJS"),
            forfait(6, "2026-12-13T11:30", "NCA", "GSPM", "GSPM"),
            reporte(6, "2026-12-13T09:30", "FBA", "ABC"));
    private static final String NOTE_OR = "Scores réels des six premières journées, publiés par la FIBB. Ensuite, "
            + "affiches du programme officiel ; dates, résultats et feuilles de match simulés.";
    private static final String NOTE_ARGENT = "Affiches du programme officiel de la FIBB ; dates, résultats et feuilles "
            + "de match simulés.";

    /**
     * Ligue de Bronze Hommes, journées 1 à 4 (Lycée classique, Cocody). Publiés par la FIBB : 5 matchs de la 1re
     * journée, les 3e et 4e journées en entier, et le classement après la 3e journée. Les 3 autres matchs de la 1re
     * journée et la 2e journée en sont déduits : le classement donne pour chaque équipe victoires, points marqués et
     * encaissés, et un seul jeu de scores le respecte (Youngsonics et OBCA n'ont joué que 2 matchs : leur rencontre de
     * la 2e journée n'a pas eu lieu). Pour ces matchs déduits, l'ordre domicile / extérieur et l'heure sont de démo.
     */
    private static final List<Reel> BRONZE_HOMMES_REELS = List.of(
            reel(1, "2026-11-22T08:30", "DON BOSCO", 62, 64, "OBCA"),
            reel(1, "2026-11-22T08:30", "ASEA", 90, 80, "BBC2P"),
            reel(1, "2026-11-22T08:30", "COMPASSION", 38, 58, "CYBOC"),
            reel(1, "2026-11-22T10:30", "AEC", 61, 46, "MBA"),
            reel(1, "2026-11-22T10:30", "CIFB", 64, 42, "JBC"),
            reel(1, "2026-11-22T10:30", "YOP 4 PANIERS", 97, 33, "AFRICA"),
            reel(1, "2026-11-22T12:30", "MBBC", 95, 51, "UE3A"),
            reel(1, "2026-11-22T12:30", "YOUNGSONICS", 40, 31, "CO DESCARTES"),
            reel(2, "2026-11-29T10:30", "CYBOC", 79, 56, "JBC"),
            reel(2, "2026-11-29T10:30", "COMPASSION", 49, 47, "MBA"),
            reel(2, "2026-11-29T10:30", "YOP 4 PANIERS", 57, 28, "BBC2P"),
            reel(2, "2026-11-29T10:30", "MBBC", 58, 55, "DON BOSCO"),
            reel(2, "2026-11-29T12:30", "ASEA", 57, 42, "CO DESCARTES"),
            reel(2, "2026-11-29T12:30", "AEC", 53, 36, "UE3A"),
            reel(2, "2026-11-29T12:30", "CIFB", 56, 51, "AFRICA"),
            reporte(2, "2026-11-29T12:30", "YOUNGSONICS", "OBCA"),
            reel(3, "2026-12-06T10:30", "ASEA", 50, 41, "CIFB"),
            reel(3, "2026-12-06T10:30", "UE3A", 58, 55, "JBC"),
            reel(3, "2026-12-06T10:30", "BBC2P", 55, 50, "AEC"),
            reel(3, "2026-12-06T10:30", "DON BOSCO", 41, 55, "YOP 4 PANIERS"),
            reel(3, "2026-12-06T12:30", "YOUNGSONICS", 62, 29, "AFRICA"),
            reel(3, "2026-12-06T12:30", "COMPASSION", 22, 50, "OBCA"),
            reel(3, "2026-12-06T12:30", "MBBC", 67, 45, "CO DESCARTES"),
            reel(3, "2026-12-06T12:30", "CYBOC", 63, 45, "MBA"),
            reel(4, "2026-12-13T10:30", "ASEA", 77, 56, "CYBOC"),
            reel(4, "2026-12-13T10:30", "UE3A", 59, 39, "MBA"),
            reel(4, "2026-12-13T10:30", "BBC2P", 41, 39, "AFRICA"),
            reel(4, "2026-12-13T10:30", "CIFB", 48, 59, "YOUNGSONICS"),
            reel(4, "2026-12-13T12:30", "COMPASSION", 48, 56, "MBBC"),
            reel(4, "2026-12-13T12:30", "OBCA", 54, 51, "YOP 4 PANIERS"),
            reel(4, "2026-12-13T12:30", "JBC", 39, 45, "CO DESCARTES"),
            reel(4, "2026-12-13T12:30", "DON BOSCO", 61, 56, "AEC"));
    private static final String NOTE_BRONZE_HOMMES = "Scores réels des quatre premières journées, publiés par la FIBB ; "
            + "feuilles de match et suite de la saison simulées.";

    /**
     * Ligue de Bronze Dames : 2e et 3e journées publiées par la FIBB (6 et 13 déc., 8 h 30). La 1re journée
     * (29 nov.) n'a pas été publiée : affiches et résultats de démonstration, choisis parmi les paires restantes.
     */
    private static final List<Reel> BRONZE_DAMES_REELS = List.of(
            simule(1, "2026-11-29T08:30", "OBC", "BBC T"),
            simule(1, "2026-11-29T08:30", "ASCAB", "CYBOC"),
            simule(1, "2026-11-29T08:30", "ASEA", "YOUNG BC"),
            simule(1, "2026-11-29T08:30", "CITADELLE", "BEACH BASKET"),
            reel(2, "2026-12-06T08:30", "OBC", 20, 41, "ASEA"),
            reel(2, "2026-12-06T08:30", "ASCAB", 39, 16, "CITADELLE"),
            reel(2, "2026-12-06T08:30", "BBC T", 74, 16, "YOUNG BC"),
            reel(2, "2026-12-06T08:30", "CYBOC", 16, 8, "BEACH BASKET"),
            reel(3, "2026-12-13T08:30", "CYBOC", 15, 50, "OBC"),
            forfait(3, "2026-12-13T08:30", "BBC T", "BEACH BASKET", "BEACH BASKET"),
            reel(3, "2026-12-13T08:30", "ASCAB", 38, 17, "YOUNG BC"),
            reel(3, "2026-12-13T08:30", "ASEA", 53, 13, "CITADELLE"));
    private static final String NOTE_BRONZE_DAMES = "Scores réels des 2e et 3e journées, publiés par la FIBB ; "
            + "1re journée, feuilles de match et suite de la saison simulées.";

    /** Clubs du site de 2022-2023 renommés en 2026-2027 d'après la FIBB : nouveau sigle → {ancien sigle, nom}. */
    private static final Map<String, String[]> RENOMMES = Map.of(
            "HYPERSONICS", new String[]{"HYPER SONIC", "Hypersonics"},
            "ABI SNIPERS", new String[]{"ABI SNIPER", "Abidjan Basketball Institut Snipers"});
    /** Nom complet et ville, quand la FIBB les donne ; sinon le club porte son sigle. */
    private static final Map<String, String[]> CLUBS_CONNUS = Map.of("INJS", new String[]{"AS INJS", "Abidjan"},
            "OCN BOUAKÉ", new String[]{"OCN Bouaké", "Bouaké"}, "KATIOLA", new String[]{"Katiola", "Katiola"});

    private static final String DOME = "Palais des sports de Treichville, Dôme";
    private static final String HALL_2 = "Palais des sports de Treichville, Hall 2";
    private static final String LYCEE_CLASSIQUE = "Lycée classique d'Abidjan, Cocody";
    private static final String PARC_DES_SPORTS = "Parc des sports de Treichville (extérieur)";

    /**
     * Week-ends sans championnat : éliminatoires de la BAL « Elite 16 » à Abidjan (communiqué FIBB), puis fêtes de fin
     * d'année (démo).
     */
    private static final Set<LocalDate> SAMEDIS_SANS_MATCH = Set.of(LocalDate.of(2026, 11, 7),
            LocalDate.of(2026, 12, 26), LocalDate.of(2027, 1, 2));

    /** Auteur des brouillons de démonstration. */
    static final String STATISTICIEN_DEMO = "Statisticien (démo)";

    private final Ecriture ecriture;
    private final JdbcClient jdbc;
    private final SaisieRepo saisies;
    private final JournalRepo journal;
    private Random r;
    private final Set<String> nomsPris = new HashSet<>();
    private final Map<String, Long> clubs = new HashMap<>();

    public SaisonDemo(Ecriture ecriture, JdbcClient jdbc, SaisieRepo saisies, JournalRepo journal) {
        this.ecriture = ecriture;
        this.saisies = saisies;
        this.journal = journal;
        this.jdbc = jdbc;
    }

    record EquipeDemo(long id, String sigle, double force, List<Profil> joueurs) {
    }

    record Profil(long id, String poste, double talent, int numero) {
    }

    /**
     * Un championnat de la saison : division, genre, nom, engagés, qualifiés, premier samedi simulé (après les
     * journées réelles), nombre de phases (1 aller, 2 aller-retour, 3 aller-retour-aller), salles, matchs réels déjà
     * connus (premières journées), note affichée sous le titre quand il y en a, et programme officiel (affiches de
     * toutes les journées, {@link ProgrammesOfficiels}) quand la FIBB l'a publié ; sans programme, le calendrier est
     * construit à partir des phases.
     */
    record Ligue(String division, String genre, String nom, List<Engage> engages, int qualifies, LocalDate debut,
                 int phases, List<String> salles, List<Reel> reels, String note, List<String> programme) {

        Ligue(String division, String genre, String nom, List<Engage> engages, int qualifies, LocalDate debut,
              int phases, List<String> salles) {
            this(division, genre, nom, engages, qualifies, debut, phases, salles, List.of(), null, List.of());
        }

        Ligue(String division, String genre, String nom, List<Engage> engages, int qualifies, LocalDate debut,
              int phases, List<String> salles, List<Reel> reels, String note) {
            this(division, genre, nom, engages, qualifies, debut, phases, salles, reels, note, List.of());
        }
    }

    public void generer(LocalDate aujourdhui) {
        r = new Random(2027);
        ecriture.saison(SAISON, LocalDate.of(2026, 10, 1), LocalDate.of(2027, 7, 31), true);
        // Reprise annoncée par la FIBB : Ligue d'Or le 1er novembre, Ligue d'Argent le 21 novembre, Bronze et Platine
        // mi-novembre, Espoirs le 21 novembre (filles le 29).
        LocalDate samedi21Novembre = LocalDate.of(2026, 11, 21);
        LocalDate samedi28Novembre = LocalDate.of(2026, 11, 28);
        // Ligue d'Or : journées 1 à 6 réelles ; la suite (dates de démo) reprend le week-end du 19 décembre.
        LocalDate samedi19Decembre = LocalDate.of(2026, 12, 19);
        List<Ligue> ligues = List.of(
                new Ligue("N1", "HOMMES", "Ligue d'Or Hommes", OR_HOMMES, 8, samedi19Decembre, 2, List.of(DOME),
                        OR_HOMMES_REELS, NOTE_OR, ProgrammesOfficiels.OR_HOMMES),
                // Format annoncé par la FIBB : aller-retour-aller, demi-finales et finale entre les 4 premières.
                new Ligue("N1", "DAMES", "Ligue d'Or Dames", OR_DAMES, 4, samedi19Decembre, 3, List.of(DOME),
                        OR_DAMES_REELS, NOTE_OR, ProgrammesOfficiels.OR_DAMES),
                // Programme officiel : poule unique en aller simple, puis quarts de finale dans les deux ligues.
                new Ligue("N2", "HOMMES", "Ligue d'Argent Hommes", ARGENT_HOMMES, 8, samedi21Novembre, 1,
                        List.of(DOME, HALL_2), List.of(), NOTE_ARGENT, ProgrammesOfficiels.ARGENT_HOMMES),
                new Ligue("N2", "DAMES", "Ligue d'Argent Dames", ARGENT_DAMES, 8, samedi21Novembre, 1,
                        List.of(DOME, HALL_2), List.of(), NOTE_ARGENT, ProgrammesOfficiels.ARGENT_DAMES),
                // Ligue de Bronze : journées réelles jusqu'au 13 décembre, suite simulée à partir du 19.
                new Ligue("N3", "HOMMES", "Ligue de Bronze Hommes", BRONZE_HOMMES, 8, samedi19Decembre, 2,
                        List.of(LYCEE_CLASSIQUE), BRONZE_HOMMES_REELS, NOTE_BRONZE_HOMMES),
                new Ligue("N3", "DAMES", "Ligue de Bronze Dames", BRONZE_DAMES, 4, samedi19Decembre, 2,
                        List.of(LYCEE_CLASSIQUE), BRONZE_DAMES_REELS, NOTE_BRONZE_DAMES),
                new Ligue("N4", "HOMMES", "Ligue de Platine Hommes", PLATINE_HOMMES, 4, samedi21Novembre, 2,
                        List.of(PARC_DES_SPORTS, HALL_2)),
                // 24 équipes : une seule phase aller dans la démo (le format réel n'est pas encore publié).
                new Ligue("ESPOIRS", "HOMMES", "Espoirs Hommes", ESPOIRS_HOMMES, 8, samedi21Novembre, 1,
                        List.of(LYCEE_CLASSIQUE, PARC_DES_SPORTS)),
                new Ligue("ESPOIRS", "DAMES", "Espoirs Dames", ESPOIRS_DAMES, 4, samedi28Novembre, 2,
                        List.of(PARC_DES_SPORTS)));
        int matchs = 0;
        for (Ligue ligue : ligues) {
            matchs += championnat(ligue, equipes(ligue), aujourdhui);
        }
        log.info("Saison de démonstration {} : {} matchs programmés", SAISON, matchs);
    }

    // ---------------------------------------------------------------- équipes

    private List<EquipeDemo> equipes(Ligue ligue) {
        boolean espoirs = ligue.division().equals("ESPOIRS");
        List<EquipeDemo> res = new ArrayList<>();
        for (Engage engage : ligue.engages()) {
            double force = engage.force() != null ? engage.force()
                    : espoirs ? forceEspoirs(engage.sigle()) : 0.85 + 0.3 * r.nextDouble();
            double niveau = switch (ligue.division()) {
                case "N1" -> 1.0;
                case "N2" -> 0.94;
                case "ESPOIRS" -> 0.86;
                default -> 0.9;
            };
            res.add(new EquipeDemo(equipe(engage.sigle(), ligue.genre(), espoirs), engage.sigle(), force,
                    effectif(ligue.genre(), 12, niveau)));
        }
        return res;
    }

    /** Les Espoirs des grands clubs de Ligue d'Or partent un peu devant. */
    private double forceEspoirs(String sigle) {
        double base = OR_HOMMES.stream().filter(e -> e.sigle().equals(sigle)).map(Engage::force).findFirst().orElse(0.95);
        return base * (0.9 + 0.2 * r.nextDouble());
    }

    /** Club par sigle : celui du site actuel s'il existe (logo compris), sinon créé avec le nom donné par la FIBB. */
    private long club(String sigle) {
        return clubs.computeIfAbsent(sigle, s -> {
            String[] renomme = RENOMMES.get(s);
            if (renomme != null) {
                String ancien = renomme[0];
                jdbc.sql("update club set sigle = ?, nom = ? where sigle = ?").params(s, renomme[1], ancien).update();
                jdbc.sql("update equipe set nom_court = ?, nom = replace(nom, ?, ?), slug = replace(slug, ?, ?) "
                                + "where nom_court = ?")
                        .params(s, ancien, s, Noms.slug(ancien), Noms.slug(s), ancien).update();
            }
            List<Long> existants = jdbc.sql("select id from club where sigle = ?").param(s).query(Long.class).list();
            if (!existants.isEmpty()) {
                return existants.get(0);
            }
            String[] connu = CLUBS_CONNUS.getOrDefault(s, new String[]{s, null});
            return ecriture.club(connu[0], s, connu[1], null, false, null);
        });
    }

    /** Équipe d'un club (« ABC Hommes », « ABC Dames », « ABC Espoirs », « ABC Espoirs Dames »), réutilisée si elle existe. */
    private long equipe(String sigle, String genre, boolean espoirs) {
        long club = club(sigle);
        boolean dames = genre.equals("DAMES");
        String nom = sigle + (espoirs ? " Espoirs" : "") + (dames ? " Dames" : espoirs ? "" : " Hommes");
        List<Long> existantes = jdbc.sql("select id from equipe where club_id = ? and genre = ? and nom = ?")
                .params(club, genre, nom).query(Long.class).list();
        if (!existantes.isEmpty()) {
            return existantes.get(0);
        }
        // Logo : celui du club, à défaut celui d'une autre équipe du club.
        String logo = jdbc.sql("""
                        select coalesce(c.logo, (select e.logo from equipe e where e.club_id = c.id and e.logo is not null
                                                 order by e.id limit 1)) from club c where c.id = ?
                        """).param(club).query(String.class).optional().orElse(null);
        return ecriture.equipe(club, nom, sigle, genre, logo, false, null);
    }

    private List<Profil> effectif(String genre, int taille, double niveau) {
        List<Profil> joueurs = new ArrayList<>();
        Set<Integer> numeros = new HashSet<>();
        for (int i = 0; i < taille; i++) {
            String poste = POSTES[i % POSTES.length];
            int numero;
            do {
                numero = r.nextDouble() < 0.7 ? 4 + r.nextInt(12) : r.nextInt(100);
            } while (!numeros.add(numero));
            double talent = niveau * (i < 5 ? 1.05 + 0.25 * r.nextDouble() : 0.75 + 0.3 * r.nextDouble());
            boolean dames = genre.equals("DAMES");
            int base = switch (poste) {
                case "Meneur" -> dames ? 168 : 183;
                case "Arrière" -> dames ? 173 : 190;
                case "Ailier" -> dames ? 178 : 196;
                case "Ailier fort" -> dames ? 182 : 201;
                default -> dames ? 187 : 207;
            };
            String nom = nomFictif(dames);
            long id = ecriture.joueur(nom, genre, 18 + r.nextInt(14), base + r.nextInt(9) - 4, poste, null, true);
            joueurs.add(new Profil(id, poste, talent, numero));
        }
        return joueurs;
    }

    private String nomFictif(boolean dames) {
        String[] prenoms = dames ? PRENOMS_F : PRENOMS_H;
        String nom;
        do {
            nom = prenoms[r.nextInt(prenoms.length)] + (r.nextDouble() < 0.25 ? " " + prenoms[r.nextInt(prenoms.length)] : "")
                    + " " + NOMS[r.nextInt(NOMS.length)];
        } while (!nomsPris.add(nom));
        return nom;
    }

    // ---------------------------------------------------------------- calendrier

    private int championnat(Ligue ligue, List<EquipeDemo> equipes, LocalDate aujourdhui) {
        String division = ligue.division();
        String genre = ligue.genre();
        String nom = ligue.nom();
        // Identifiant stable (adresse des pages) : « n1-hommes-2026-2027 », « espoirs-dames-2026-2027 »…
        String id = Noms.slug(division + " " + (genre.equals("DAMES") ? "Dames" : "Hommes")) + "-" + SAISON;
        int n = equipes.size();
        Map<String, Integer> indices = new HashMap<>();
        for (int i = 0; i < n; i++) {
            indices.put(equipes.get(i).sigle(), i);
        }
        Map<String, Reel> reels = new HashMap<>();
        List<List<int[]>> toursReels = new ArrayList<>();
        for (Reel m : ligue.reels()) {
            reels.put(m.journee() + "|" + m.domicile() + "|" + m.exterieur(), m);
            while (toursReels.size() < m.journee()) {
                toursReels.add(new ArrayList<>());
            }
            toursReels.get(m.journee() - 1).add(new int[]{indice(indices, m.domicile()), indice(indices, m.exterieur())});
        }
        List<List<int[]>> tours;
        int journees;
        if (!ligue.programme().isEmpty()) {
            // Programme officiel : toutes les journées données une à une (retours compris)
            tours = new ArrayList<>();
            for (String ligne : ligue.programme()) {
                tours.add(ProgrammesOfficiels.journee(ligne).stream()
                        .map(a -> new int[]{indice(indices, a[0]), indice(indices, a[1])}).toList());
            }
            journees = tours.size();
        } else {
            tours = toursReels.isEmpty() ? rotation(n) : completer(n, toursReels);
            journees = tours.size() * ligue.phases();
        }
        ecriture.competition(id, SAISON, division, genre, nom, journees, ligue.qualifies(), true, null);
        if (!feuillesCompletes(id)) {
            jdbc.sql("update competition set feuilles_detaillees = false where id = ?").param(id).update();
        }
        if (ligue.note() != null) {
            jdbc.sql("update competition set note = ? where id = ?").params(ligue.note(), id).update();
        }
        for (EquipeDemo e : equipes) {
            ecriture.participation(id, e.id(), null);
            e.joueurs().forEach(j -> ecriture.effectif(id, e.id(), j.id(), j.numero()));
            ecriture.staff(id, e.id(), nomFictif(r.nextDouble() < 0.2), "Entraîneur", "TECHNIQUE");
            ecriture.staff(id, e.id(), nomFictif(r.nextDouble() < 0.3), "Entraîneur adjoint", "TECHNIQUE");
        }
        int nombre = 0;
        int reports = 0;
        int reelsPlaces = 0;
        LocalDate samedi = ligue.debut().minusWeeks(1);
        for (int j = 0; j < journees; j++) {
            // Phases : aller, retour (réceptions inversées), puis de nouveau aller pour un aller-retour-aller ;
            // jamais de retour calculé avec un programme officiel (une entrée par journée)
            boolean retour = j / tours.size() % 2 == 1;
            boolean journeeReelle = j < toursReels.size();
            List<int[]> paires = tours.get(j % tours.size());
            if (!journeeReelle) {
                do {
                    samedi = samedi.plusWeeks(1);
                } while (SAMEDIS_SANS_MATCH.contains(samedi));
            }
            for (int k = 0; k < paires.size(); k++) {
                int[] p = paires.get(k);
                EquipeDemo dom = equipes.get(retour ? p[1] : p[0]);
                EquipeDemo ext = equipes.get(retour ? p[0] : p[1]);
                Reel reel = journeeReelle ? reels.get((j + 1) + "|" + dom.sigle() + "|" + ext.sigle()) : null;
                if (journeeReelle && reel == null) {
                    reel = reels.get((j + 1) + "|" + ext.sigle() + "|" + dom.sigle());
                    if (reel != null) {
                        // Programme et match joué inversés (SOA-JCA joué chez JCA) : le match joué fait foi
                        EquipeDemo d = dom;
                        dom = ext;
                        ext = d;
                    }
                }
                LocalDateTime date;
                if (reel != null) {
                    reelsPlaces++;
                    date = reel.date();
                    if (reel.simule()) {
                        reel = null; // journée non publiée : affiche et résultat de démonstration
                    }
                } else if (division.equals("N3") && !reels.isEmpty()) {
                    // Suite de la Ligue de Bronze au Lycée classique, le dimanche sur quatre terrains : les Dames à
                    // 8 h 30, les Hommes à 10 h 30 puis 12 h 30
                    LocalDate jour = samedi.with(DayOfWeek.SUNDAY);
                    date = jour.atTime(genre.equals("DAMES") ? LocalTime.of(8, 30) : LocalTime.of(k < 4 ? 10 : 12, 30));
                } else if (!reels.isEmpty()) {
                    // Suite de la Ligue d'Or au Dôme : les Dames le samedi, les Hommes le dimanche
                    LocalDate jour = genre.equals("DAMES") ? samedi : samedi.with(DayOfWeek.SUNDAY);
                    date = jour.atTime(LocalTime.of(9 + 2 * k, 0));
                } else {
                    LocalDate jour = k % 2 == 0 ? samedi : samedi.with(DayOfWeek.SUNDAY);
                    date = jour.atTime(LocalTime.of(14 + 2 * (k / 2 % 4), 0));
                }
                String salle = ligue.salles().get(k % ligue.salles().size());
                boolean joue = date.toLocalDate().isBefore(aujourdhui);
                boolean dernierWeekEnd = joue && !date.toLocalDate().isBefore(aujourdhui.minusDays(7));
                nombre++;
                if (reel != null && reel.reporte()) {
                    ecriture.rencontre(id, "SAISON_REGULIERE", j + 1, "Journée " + (j + 1), date, salle, dom.id(), ext.id(),
                            "REPORTE", null, null, null, true, null);
                    continue;
                }
                if (reel != null && reel.forfaitDe() != null) {
                    long forfait = reel.forfaitDe().equals(dom.sigle()) ? dom.id() : ext.id();
                    ecriture.rencontre(id, "SAISON_REGULIERE", j + 1, "Journée " + (j + 1), date, salle, dom.id(), ext.id(),
                            "FORFAIT", reel.scoreDomicile(), reel.scoreExterieur(), forfait, true, null);
                    continue;
                }
                if (reel != null && reel.scoreDomicile() == null) {
                    // Score pas encore publié par la FIBB : à saisir au back-office
                    ecriture.rencontre(id, "SAISON_REGULIERE", j + 1, "Journée " + (j + 1), date, salle, dom.id(), ext.id(),
                            "PROGRAMME", null, null, null, true, null);
                    continue;
                }
                if (reel != null) {
                    Simule simule = simulerEtEnregistrer(id, j + 1, date, salle, dom, ext, reel.scoreDomicile(),
                            reel.scoreExterieur());
                    if (dernierWeekEnd) {
                        Instant quand = date.plusHours(4).atZone(ZoneId.of("Africa/Abidjan")).toInstant();
                        tracer(ActionJournal.PUBLICATION, simule.rencontre(), quand,
                                resume(nom, j + 1, dom, ext, simule.feuille()));
                    }
                    continue;
                }
                // Un match reporté par saison dans les divisions inférieures, pour montrer le statut
                if (joue && reports == 0 && !division.equals("N1") && j == 2 && k == 1) {
                    ecriture.rencontre(id, "SAISON_REGULIERE", j + 1, "Journée " + (j + 1), date, salle, dom.id(), ext.id(),
                            "REPORTE", null, null, null, true, null);
                    reports++;
                    continue;
                }
                if (!joue) {
                    ecriture.rencontre(id, "SAISON_REGULIERE", j + 1, "Journée " + (j + 1), date, salle, dom.id(), ext.id(),
                            "PROGRAMME", null, null, null, true, null);
                } else if (dernierWeekEnd && !division.equals("N1")) {
                    // Week-end à saisir : un brouillon par championnat, le reste en attente
                    long rencontre = ecriture.rencontre(id, "SAISON_REGULIERE", j + 1, "Journée " + (j + 1), date, salle,
                            dom.id(), ext.id(), "PROGRAMME", null, null, null, true, null);
                    if (k == 0) {
                        SaisieFeuille feuille = simuler(rencontre, dom, ext, null, null);
                        if (division.equals("N2") && genre.equals("HOMMES")) {
                            feuille = fauteDeFrappe(feuille);
                        }
                        feuille = pointsSeulement(feuille);
                        Instant quand = date.plusHours(5).atZone(ZoneId.of("Africa/Abidjan")).toInstant();
                        saisies.enregistrerBrouillon(new Brouillon(rencontre, feuille, null, STATISTICIEN_DEMO, quand));
                        tracer(ActionJournal.BROUILLON, rencontre, quand, resume(nom, j + 1, dom, ext, feuille));
                    }
                } else if (division.equals("ESPOIRS") && genre.equals("HOMMES") && j == 1 && k == 0) {
                    // Forfait (score 20-0, règlement FIBA), comme en 2e journée Espoirs réelle
                    ecriture.rencontre(id, "SAISON_REGULIERE", j + 1, "Journée " + (j + 1), date, salle, dom.id(), ext.id(),
                            "FORFAIT", 20, 0, ext.id(), true, null);
                } else {
                    Simule simule = simulerEtEnregistrer(id, j + 1, date, salle, dom, ext, null, null);
                    if (dernierWeekEnd) {
                        // N1 : feuilles saisies et publiées le soir même (journal du back-office)
                        Instant quand = date.plusHours(4).atZone(ZoneId.of("Africa/Abidjan")).toInstant();
                        tracer(ActionJournal.PUBLICATION, simule.rencontre(), quand,
                                resume(nom, j + 1, dom, ext, simule.feuille()));
                    }
                }
            }
        }
        if (reelsPlaces != ligue.reels().size()) {
            throw new IllegalStateException(nom + " : " + (ligue.reels().size() - reelsPlaces)
                    + " match(s) réel(s) absent(s) du calendrier");
        }
        return nombre;
    }

    private static int indice(Map<String, Integer> indices, String sigle) {
        Integer i = indices.get(sigle);
        if (i == null) {
            throw new IllegalStateException("Équipe non engagée : " + sigle);
        }
        return i;
    }

    /**
     * Complète un calendrier dont les premières journées sont connues (nombre pair d'équipes) : chaque équipe rencontre
     * toutes les autres une fois. Recherche en profondeur des journées restantes ; l'équipe qui a le moins reçu reçoit.
     */
    static List<List<int[]>> completer(int n, List<List<int[]>> connues) {
        boolean[][] joue = new boolean[n][n];
        int[] receptions = new int[n];
        for (List<int[]> tour : connues) {
            for (int[] p : tour) {
                if (joue[p[0]][p[1]]) {
                    throw new IllegalStateException("Match réel en double : " + p[0] + "-" + p[1]);
                }
                joue[p[0]][p[1]] = joue[p[1]][p[0]] = true;
                receptions[p[0]]++;
            }
        }
        List<List<int[]>> suite = new ArrayList<>();
        if (!journees(n, joue, n - 1 - connues.size(), suite)) {
            throw new IllegalStateException("Calendrier impossible à compléter");
        }
        List<List<int[]>> tours = new ArrayList<>(connues);
        for (List<int[]> tour : suite) {
            List<int[]> orientes = new ArrayList<>();
            for (int[] p : tour) {
                int[] o = receptions[p[0]] <= receptions[p[1]] ? p : new int[]{p[1], p[0]};
                receptions[o[0]]++;
                orientes.add(o);
            }
            tours.add(orientes);
        }
        return tours;
    }

    private static boolean journees(int n, boolean[][] joue, int restantes, List<List<int[]>> suite) {
        return restantes == 0 || apparier(n, joue, new boolean[n], new ArrayList<>(), restantes, suite);
    }

    /** Une journée = un appariement parfait parmi les matchs pas encore joués. */
    private static boolean apparier(int n, boolean[][] joue, boolean[] pris, List<int[]> tour, int restantes,
                                    List<List<int[]>> suite) {
        int a = 0;
        while (a < n && pris[a]) {
            a++;
        }
        if (a == n) {
            suite.add(new ArrayList<>(tour));
            if (journees(n, joue, restantes - 1, suite)) {
                return true;
            }
            suite.remove(suite.size() - 1);
            return false;
        }
        pris[a] = true;
        for (int b = a + 1; b < n; b++) {
            if (!pris[b] && !joue[a][b]) {
                pris[b] = true;
                joue[a][b] = joue[b][a] = true;
                tour.add(new int[]{a, b});
                if (apparier(n, joue, pris, tour, restantes, suite)) {
                    return true;
                }
                tour.remove(tour.size() - 1);
                joue[a][b] = joue[b][a] = false;
                pris[b] = false;
            }
        }
        pris[a] = false;
        return false;
    }

    /** Méthode du cercle : chaque équipe rencontre toutes les autres une fois (une exempte si nombre impair). */
    static List<List<int[]>> rotation(int n) {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ids.add(i);
        }
        if (n % 2 == 1) {
            ids.add(-1);
        }
        int m = ids.size();
        List<List<int[]>> tours = new ArrayList<>();
        for (int t = 0; t < m - 1; t++) {
            List<int[]> paires = new ArrayList<>();
            for (int i = 0; i < m / 2; i++) {
                int a = ids.get(i);
                int b = ids.get(m - 1 - i);
                if (a >= 0 && b >= 0) {
                    paires.add(t % 2 == 0 ? new int[]{a, b} : new int[]{b, a});
                }
            }
            tours.add(paires);
            ids.add(1, ids.remove(m - 1));
        }
        return tours;
    }

    // ---------------------------------------------------------------- simulation d'un match

    record Simule(long rencontre, SaisieFeuille feuille) {
    }

    /** Match joué : score réel s'il est donné (cibles non nulles), sinon simulé ; feuille simulée dans les deux cas. */
    private Simule simulerEtEnregistrer(String competition, int journee, LocalDateTime date, String salle,
                                        EquipeDemo dom, EquipeDemo ext, Integer cibleDom, Integer cibleExt) {
        long rencontre = ecriture.rencontre(competition, "SAISON_REGULIERE", journee, "Journée " + journee, date, salle,
                dom.id(), ext.id(), "TERMINE", 0, 0, null, true, null);
        SaisieFeuille feuille = simuler(rencontre, dom, ext, cibleDom, cibleExt);
        if (!feuillesCompletes(competition)) {
            feuille = pointsSeulement(feuille);
        }
        jdbc.sql("update rencontre set score_domicile = ?, score_exterieur = ? where id = ?")
                .params(feuille.scoreDomicile(), feuille.scoreExterieur(), rencontre).update();
        ecriture.periodes(rencontre, feuille.periodes());
        ecriture.lignes(feuille.lignes());
        return new Simule(rencontre, feuille);
    }

    /**
     * Feuilles complètes (FIBA LiveStats) en Ligue d'Or seulement ; dans les autres ligues, la feuille remplie à la
     * main ne donne que les points de chaque joueur.
     */
    private static boolean feuillesCompletes(String competition) {
        return competition.startsWith("n1-");
    }

    /** La même feuille réduite aux points de chaque joueur entré en jeu (score et quarts-temps inchangés). */
    private static SaisieFeuille pointsSeulement(SaisieFeuille f) {
        return new SaisieFeuille(f.statut(), f.scoreDomicile(), f.scoreExterieur(), f.forfaitEquipeId(), f.periodes(),
                f.lignes().stream().filter(LigneStat::aJoue)
                        .map(l -> LigneStat.pointsSeulement(l.matchId(), l.equipeId(), l.joueurId(), l.points()))
                        .toList());
    }

    // ---------------------------------------------------------------- journal du back-office

    private void tracer(ActionJournal action, long rencontre, Instant quand, String resume) {
        journal.ajouter(new EntreeJournal(null, quand, null, STATISTICIEN_DEMO, action, rencontre, resume));
    }

    /** Même forme que le journal du back-office : « Ligue d'Argent Hommes · J3 · RBB 78-74 OBC (22 joueurs) ». */
    private static String resume(String competition, int journee, EquipeDemo dom, EquipeDemo ext, SaisieFeuille f) {
        return competition + " · J" + journee + " · " + dom.sigle() + " " + f.scoreDomicile() + "-" + f.scoreExterieur()
                + " " + ext.sigle() + " (" + f.lignes().size() + " joueurs)";
    }

    /**
     * Feuille simulée cohérente : points = score, quarts-temps = score, 200 minutes par équipe. Avec des cibles (score
     * réel), la feuille est ajustée pour retomber exactement sur ce score.
     */
    private SaisieFeuille simuler(long rencontre, EquipeDemo dom, EquipeDemo ext, Integer cibleDom, Integer cibleExt) {
        double avantage = 1.03; // avantage du terrain
        List<LigneStat> ld = simulerEquipe(rencontre, dom, dom.force() * avantage, ext.force(), cibleDom, cibleExt);
        List<LigneStat> le = simulerEquipe(rencontre, ext, ext.force(), dom.force() * avantage, cibleExt, cibleDom);
        int sd = ld.stream().mapToInt(LigneStat::points).sum();
        int se = le.stream().mapToInt(LigneStat::points).sum();
        if (sd == se) { // pas de prolongation dans la démo : un lancer franc de plus au meilleur marqueur
            LigneStat l = ld.get(0);
            ld.set(0, new LigneStat(l.matchId(), l.equipeId(), l.joueurId(), l.titulaire(), l.minutes(), l.tirs2Reussis(),
                    l.tirs2Tentes(), l.tirs3Reussis(), l.tirs3Tentes(), l.lfReussis() + 1, l.lfTentes() + 1,
                    l.rebondsOffensifs(), l.rebondsDefensifs(), l.passes(), l.ballesPerdues(), l.interceptions(),
                    l.contres(), l.fautes(), l.fautesProvoquees(), l.plusMoins()));
            sd++;
        }
        ld = plusMoins(ld, sd - se);
        le = plusMoins(le, se - sd);
        int[] qd = quarts(sd);
        int[] qe = quarts(se);
        List<Periode> periodes = new ArrayList<>();
        for (int q = 0; q < 4; q++) {
            periodes.add(new Periode(q + 1, qd[q], qe[q]));
        }
        List<LigneStat> toutes = new ArrayList<>(ld);
        toutes.addAll(le);
        return new SaisieFeuille(StatutMatch.TERMINE, sd, se, null, periodes, toutes);
    }

    /**
     * Faute de frappe typique : deux paniers à 2 points de trop pour le meilleur marqueur de l'équipe qui reçoit. La
     * somme des points ne correspond plus au score : les contrôles bloquent la publication.
     */
    private static SaisieFeuille fauteDeFrappe(SaisieFeuille f) {
        List<LigneStat> lignes = new ArrayList<>(f.lignes());
        LigneStat l = lignes.get(0);
        lignes.set(0, new LigneStat(l.matchId(), l.equipeId(), l.joueurId(), l.titulaire(), l.minutes(),
                l.tirs2Reussis() + 2, l.tirs2Tentes() + 2, l.tirs3Reussis(), l.tirs3Tentes(), l.lfReussis(),
                l.lfTentes(), l.rebondsOffensifs(), l.rebondsDefensifs(), l.passes(), l.ballesPerdues(),
                l.interceptions(), l.contres(), l.fautes(), l.fautesProvoquees(), l.plusMoins()));
        return new SaisieFeuille(f.statut(), f.scoreDomicile(), f.scoreExterieur(), null, f.periodes(), lignes);
    }

    private List<LigneStat> simulerEquipe(long rencontre, EquipeDemo e, double force, double forceAdverse,
                                          Integer cible, Integer cibleAdverse) {
        List<Profil> joueurs = new ArrayList<>(e.joueurs());
        joueurs.sort((a, b) -> Double.compare(b.talent(), a.talent()));
        int n = joueurs.size();
        // Minutes : 5 titulaires, 5 remplaçants, 2 en fin de banc ; total exact de 200
        double[] min = new double[n];
        for (int i = 0; i < n; i++) {
            min[i] = i < 5 ? 27 + 8 * r.nextDouble() : i < 10 ? 6 + 12 * r.nextDouble() : r.nextDouble() < 0.4 ? 2 + 5 * r.nextDouble() : 0;
        }
        int[] minutes = arrondirA(min, 200);
        // Score réel connu : le rapport des scores remplace celui des forces, le volume de tirs suit le score
        double ratio = cible == null ? Math.sqrt(force / forceAdverse)
                : borne(Math.sqrt((double) cible / cibleAdverse), 0.55, 1.8);
        double volume = cible == null ? 1 : Math.pow(cible / 64.0, 0.35);
        int fga = (int) Math.round((58 + 8 * r.nextDouble() + 4 * (ratio - 1)) * volume);
        double[] usage = new double[n];
        for (int i = 0; i < n; i++) {
            double p = switch (joueurs.get(i).poste()) {
                case "Meneur", "Arrière" -> 1.1;
                case "Ailier" -> 1.05;
                default -> 0.92;
            };
            usage[i] = minutes[i] * Math.pow(joueurs.get(i).talent(), 2.2) * p;
        }
        int[] tirs = repartir(fga, usage);
        int[] lft = repartir((int) Math.round(fga * (0.22 + 0.12 * r.nextDouble())), usage);
        int[][] stats = new int[n][12];
        int manques = 0;
        for (int i = 0; i < n; i++) {
            Profil p = joueurs.get(i);
            double tendance3 = switch (p.poste()) {
                case "Meneur" -> 0.38;
                case "Arrière" -> 0.45;
                case "Ailier" -> 0.33;
                case "Ailier fort" -> 0.16;
                default -> 0.04;
            };
            double pr2 = borne(0.43 * Math.pow(ratio, 0.8) * Math.pow(p.talent(), 0.35), 0.25, 0.68);
            double pr3 = borne(0.29 * Math.pow(ratio, 0.6) * Math.pow(p.talent(), 0.3), 0.12, 0.5);
            double prLf = borne(0.6 + 0.15 * (p.talent() - 0.8) + 0.08 * r.nextDouble(), 0.4, 0.92);
            int t3t = binomiale(tirs[i], tendance3);
            int t2t = tirs[i] - t3t;
            int t2r = binomiale(t2t, pr2);
            int t3r = binomiale(t3t, pr3);
            int lfr = binomiale(lft[i], prLf);
            stats[i][0] = t2r;
            stats[i][1] = t2t;
            stats[i][2] = t3r;
            stats[i][3] = t3t;
            stats[i][4] = lfr;
            stats[i][5] = lft[i];
        }
        if (cible != null) {
            ajuster(stats, minutes, cible);
        }
        for (int[] st : stats) {
            manques += (st[1] - st[0]) + (st[3] - st[2]);
        }
        double[] reb = new double[n];
        double[] passes = new double[n];
        double[] inter = new double[n];
        double[] contres = new double[n];
        double[] fautes = new double[n];
        for (int i = 0; i < n; i++) {
            String poste = joueurs.get(i).poste();
            double t = joueurs.get(i).talent();
            reb[i] = minutes[i] * t * switch (poste) {
                case "Pivot" -> 1.7;
                case "Ailier fort" -> 1.4;
                case "Ailier" -> 1.0;
                case "Arrière" -> 0.7;
                default -> 0.55;
            };
            passes[i] = minutes[i] * t * switch (poste) {
                case "Meneur" -> 2.6;
                case "Arrière" -> 1.3;
                case "Ailier" -> 1.0;
                case "Ailier fort" -> 0.7;
                default -> 0.5;
            };
            inter[i] = minutes[i] * (poste.equals("Meneur") || poste.equals("Arrière") ? 1.4 : 0.8);
            contres[i] = minutes[i] * (poste.equals("Pivot") ? 2.2 : poste.equals("Ailier fort") ? 1.2 : 0.25);
            fautes[i] = minutes[i];
        }
        int[] ros = repartir((int) Math.round(manques * (0.26 + 0.08 * r.nextDouble())), reb);
        int[] rds = repartir((int) Math.round(24 + 8 * r.nextDouble() * Math.sqrt(force)), reb);
        int reussis = 0;
        for (int[] s : stats) {
            reussis += s[0] + s[2];
        }
        int[] pds = repartir((int) Math.round(reussis * (0.45 + 0.2 * r.nextDouble())), passes);
        int[] ins = repartir((int) Math.round(5 + 5 * r.nextDouble()), inter);
        int[] cts = repartir((int) Math.round(1 + 4 * r.nextDouble()), contres);
        int[] bps = repartir((int) Math.round(11 + 8 * r.nextDouble()), usage);
        int[] fs = fautesBornees((int) Math.round(15 + 7 * r.nextDouble()), fautes);
        int[] fps = repartir((int) Math.round(15 + 7 * r.nextDouble()), usage);
        List<LigneStat> lignes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (minutes[i] == 0) {
                continue; // inscrit mais n'a pas joué
            }
            lignes.add(new LigneStat(rencontre, e.id(), joueurs.get(i).id(), i < 5, minutes[i], stats[i][0], stats[i][1],
                    stats[i][2], stats[i][3], stats[i][4], stats[i][5], ros[i], rds[i], pds[i], bps[i], ins[i], cts[i],
                    fs[i], fps[i], null));
        }
        lignes.sort((a, b) -> Integer.compare(b.points(), a.points()));
        return lignes;
    }

    /**
     * Ramène les points d'une équipe au score réel : tirs manqués convertis en paniers (ou l'inverse), joueur tiré au
     * sort selon son temps de jeu. Colonnes : 2 pts réussis, tentés, 3 pts réussis, tentés, LF réussis, tentés.
     */
    private void ajuster(int[][] stats, int[] minutes, int cible) {
        double[] poids = Arrays.stream(minutes).asDoubleStream().toArray();
        int ecart = cible;
        for (int[] st : stats) {
            ecart -= 2 * st[0] + 3 * st[2] + st[4];
        }
        while (ecart != 0) {
            int[] st = stats[tirage(poids)];
            if (ecart >= 2) {
                st[1] += st[1] == st[0] ? 1 : 0;
                st[0]++;
                ecart -= 2;
            } else if (ecart == 1) {
                st[5] += st[5] == st[4] ? 1 : 0;
                st[4]++;
                ecart--;
            } else if (ecart == -1 && st[4] > 0) {
                st[4]--;
                ecart++;
            } else if (st[0] > 0) {
                st[0]--;
                ecart += 2;
            } else if (st[2] > 0) {
                st[2]--;
                ecart += 3;
            }
        }
    }

    private int tirage(double[] poids) {
        int[] un = repartir(1, poids);
        for (int i = 0; i < un.length; i++) {
            if (un[i] > 0) {
                return i;
            }
        }
        return 0;
    }

    /** +/− : écart du match au prorata du temps de jeu, avec du bruit ; la somme fait 5 × l'écart. */
    private List<LigneStat> plusMoins(List<LigneStat> lignes, int ecart) {
        List<LigneStat> res = new ArrayList<>();
        int somme = 0;
        for (LigneStat l : lignes) {
            int pm = (int) Math.round(ecart * l.minutes() / 40.0 + (r.nextGaussian() * 4));
            somme += pm;
            res.add(avecPlusMoins(l, pm));
        }
        int reste = 5 * ecart - somme;
        int iMax = 0;
        for (int i = 1; i < res.size(); i++) {
            if (res.get(i).minutes() > res.get(iMax).minutes()) {
                iMax = i;
            }
        }
        LigneStat l = res.get(iMax);
        res.set(iMax, avecPlusMoins(l, l.plusMoins() + reste));
        return res;
    }

    private static LigneStat avecPlusMoins(LigneStat l, int pm) {
        return new LigneStat(l.matchId(), l.equipeId(), l.joueurId(), l.titulaire(), l.minutes(), l.tirs2Reussis(),
                l.tirs2Tentes(), l.tirs3Reussis(), l.tirs3Tentes(), l.lfReussis(), l.lfTentes(), l.rebondsOffensifs(),
                l.rebondsDefensifs(), l.passes(), l.ballesPerdues(), l.interceptions(), l.contres(), l.fautes(),
                l.fautesProvoquees(), pm);
    }

    private int[] quarts(int total) {
        double[] p = new double[4];
        for (int i = 0; i < 4; i++) {
            p[i] = 0.8 + 0.4 * r.nextDouble();
        }
        return arrondirA(p, total);
    }

    /** Répartit un total entier proportionnellement aux poids (reste attribué aux plus grandes parts). */
    private static int[] arrondirA(double[] poids, int total) {
        double somme = 0;
        for (double p : poids) {
            somme += p;
        }
        int[] res = new int[poids.length];
        if (somme == 0) {
            return res;
        }
        double[] restes = new double[poids.length];
        int attribue = 0;
        for (int i = 0; i < poids.length; i++) {
            double v = poids[i] / somme * total;
            res[i] = (int) Math.floor(v);
            restes[i] = v - res[i];
            attribue += res[i];
        }
        List<Integer> ordre = new ArrayList<>();
        for (int i = 0; i < poids.length; i++) {
            ordre.add(i);
        }
        ordre.sort((a, b) -> Double.compare(restes[b], restes[a]));
        for (int k = 0; k < total - attribue; k++) {
            res[ordre.get(k % ordre.size())]++;
        }
        return res;
    }

    /** Tirage aléatoire de {@code total} unités selon les poids. */
    private int[] repartir(int total, double[] poids) {
        int[] res = new int[poids.length];
        double somme = 0;
        for (double p : poids) {
            somme += p;
        }
        if (somme <= 0 || total <= 0) {
            return res;
        }
        for (int k = 0; k < total; k++) {
            double x = r.nextDouble() * somme;
            for (int i = 0; i < poids.length; i++) {
                x -= poids[i];
                if (x <= 0) {
                    res[i]++;
                    break;
                }
            }
        }
        return res;
    }

    /** Fautes : au plus 5 par joueur (exclusion). */
    private int[] fautesBornees(int total, double[] poids) {
        int[] res = new int[poids.length];
        double[] p = poids.clone();
        for (int k = 0; k < total; k++) {
            int[] un = repartir(1, p);
            for (int i = 0; i < un.length; i++) {
                if (un[i] > 0) {
                    res[i]++;
                    if (res[i] >= 5) {
                        p[i] = 0;
                    }
                }
            }
        }
        return res;
    }

    private int binomiale(int n, double p) {
        int k = 0;
        for (int i = 0; i < n; i++) {
            if (r.nextDouble() < p) {
                k++;
            }
        }
        return k;
    }

    private static double borne(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
