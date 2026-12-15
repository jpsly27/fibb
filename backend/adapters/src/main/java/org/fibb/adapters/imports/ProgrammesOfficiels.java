package org.fibb.adapters.imports;

import java.util.Arrays;
import java.util.List;

/**
 * Programmes officiels de la saison 2026-2027 publiés par la FIBB (« Draft Calendrier Compétitions 2026-2027 », saison
 * régulière de la Ligue d'Or et de la Ligue d'Argent) : les affiches de chaque journée, domicile d'abord. Le document
 * ne donne pas la date des journées : la démo garde les siennes.
 * <p>
 * Une journée par ligne, « DOMICILE - EXTÉRIEUR » séparés par « | », avec les sigles de la démo (le PDF écrit TA6,
 * PHENIX, BETHANY, U16 CI). Deux coquilles du PDF corrigées, chacune signalée sur sa ligne. Vérifiés : chaque équipe
 * joue une fois par journée, chaque affiche revient le bon nombre de fois (une par phase), retour = aller inversé.
 */
final class ProgrammesOfficiels {

    private ProgrammesOfficiels() {
    }

    /** Ligue d'Or Hommes : 12 équipes, aller-retour (22 journées). */
    static final List<String> OR_HOMMES = List.of(
            "FUSION - WARRIORS | CBA - SOA | HYPERSONICS - AZUR | INJS - JCA | ABC - ABI SNIPERS | ASA - GLOBAL",
            "SOA - FUSION | AZUR - WARRIORS | JCA - CBA | ABI SNIPERS - HYPERSONICS | GLOBAL - INJS | ASA - ABC",
            "FUSION - AZUR | SOA - JCA | WARRIORS - ABI SNIPERS | HYPERSONICS - ASA | CBA - GLOBAL | INJS - ABC",
            "JCA - FUSION | ABI SNIPERS - AZUR | GLOBAL - SOA | ASA - WARRIORS | ABC - CBA | INJS - HYPERSONICS",
            "FUSION - ABI SNIPERS | JCA - GLOBAL | AZUR - ASA | SOA - ABC | WARRIORS - INJS | CBA - HYPERSONICS",
            "GLOBAL - FUSION | ASA - ABI SNIPERS | ABC - JCA | INJS - AZUR | HYPERSONICS - SOA | CBA - WARRIORS",
            "FUSION - ASA | GLOBAL - ABC | ABI SNIPERS - INJS | JCA - HYPERSONICS | AZUR - CBA | SOA - WARRIORS",
            "ABC - FUSION | INJS - ASA | HYPERSONICS - GLOBAL | CBA - ABI SNIPERS | WARRIORS - JCA | SOA - AZUR",
            "FUSION - INJS | ABC - HYPERSONICS | ASA - CBA | GLOBAL - WARRIORS | ABI SNIPERS - SOA | JCA - AZUR",
            // Le PDF écrit « SOA - ABC » (ABC deux fois, ASA absente) ; la 21e journée donne bien « ASA - SOA ».
            "HYPERSONICS - FUSION | CBA - INJS | WARRIORS - ABC | SOA - ASA | AZUR - GLOBAL | JCA - ABI SNIPERS",
            "FUSION - CBA | HYPERSONICS - WARRIORS | INJS - SOA | ABC - AZUR | ASA - JCA | GLOBAL - ABI SNIPERS",
            "WARRIORS - FUSION | SOA - CBA | AZUR - HYPERSONICS | JCA - INJS | ABI SNIPERS - ABC | GLOBAL - ASA",
            "FUSION - SOA | WARRIORS - AZUR | CBA - JCA | HYPERSONICS - ABI SNIPERS | INJS - GLOBAL | ABC - ASA",
            "AZUR - FUSION | JCA - SOA | ABI SNIPERS - WARRIORS | GLOBAL - CBA | ASA - HYPERSONICS | ABC - INJS",
            "FUSION - JCA | AZUR - ABI SNIPERS | SOA - GLOBAL | HYPERSONICS - INJS | WARRIORS - ASA | CBA - ABC",
            "ABI SNIPERS - FUSION | GLOBAL - JCA | ASA - AZUR | ABC - SOA | INJS - WARRIORS | HYPERSONICS - CBA",
            "FUSION - GLOBAL | ABI SNIPERS - ASA | JCA - ABC | AZUR - INJS | SOA - HYPERSONICS | WARRIORS - CBA",
            "ASA - FUSION | ABC - GLOBAL | INJS - ABI SNIPERS | HYPERSONICS - JCA | CBA - AZUR | WARRIORS - SOA",
            "FUSION - ABC | ASA - INJS | GLOBAL - HYPERSONICS | ABI SNIPERS - CBA | JCA - WARRIORS | AZUR - SOA",
            "INJS - FUSION | HYPERSONICS - ABC | CBA - ASA | WARRIORS - GLOBAL | SOA - ABI SNIPERS | AZUR - JCA",
            "FUSION - HYPERSONICS | INJS - CBA | ABC - WARRIORS | ASA - SOA | GLOBAL - AZUR | ABI SNIPERS - JCA",
            "CBA - FUSION | WARRIORS - HYPERSONICS | SOA - INJS | AZUR - ABC | JCA - ASA | ABI SNIPERS - GLOBAL");

    /** Ligue d'Or Dames : 8 équipes, aller-retour-aller (21 journées). */
    static final List<String> OR_DAMES = List.of(
            "DIGITAL - NCA | INJS - CSA T | FBA - GSPM | ABC - SOA",
            "NCA - ABC | GSPM - SOA | CSA T - DIGITAL | INJS - FBA",
            "ABC - GSPM | NCA - CSA T | SOA - INJS | DIGITAL - FBA",
            "CSA T - ABC | INJS - GSPM | FBA - NCA | DIGITAL - SOA",
            "ABC - INJS | CSA T - FBA | GSPM - DIGITAL | NCA - SOA",
            "FBA - ABC | DIGITAL - INJS | SOA - CSA T | NCA - GSPM",
            "ABC - DIGITAL | FBA - SOA | INJS - NCA | CSA T - GSPM",
            "SOA - ABC | NCA - DIGITAL | GSPM - FBA | CSA T - INJS",
            "ABC - NCA | SOA - GSPM | DIGITAL - CSA T | FBA - INJS",
            "GSPM - ABC | CSA T - NCA | INJS - SOA | FBA - DIGITAL",
            "ABC - CSA T | GSPM - INJS | NCA - FBA | SOA - DIGITAL",
            "INJS - ABC | FBA - CSA T | DIGITAL - GSPM | SOA - NCA",
            "ABC - FBA | INJS - DIGITAL | CSA T - SOA | GSPM - NCA",
            "DIGITAL - ABC | SOA - FBA | NCA - INJS | GSPM - CSA T",
            "ABC - SOA | DIGITAL - NCA | FBA - GSPM | INJS - CSA T",
            "NCA - ABC | GSPM - SOA | CSA T - DIGITAL | INJS - FBA",
            "ABC - GSPM | NCA - CSA T | SOA - INJS | DIGITAL - FBA",
            "CSA T - ABC | INJS - GSPM | FBA - NCA | DIGITAL - SOA",
            "ABC - INJS | CSA T - FBA | GSPM - DIGITAL | NCA - SOA",
            "FBA - ABC | DIGITAL - INJS | SOA - CSA T | NCA - GSPM",
            "ABC - DIGITAL | FBA - SOA | INJS - NCA | CSA T - GSPM");

    /** Ligue d'Argent Hommes : 16 équipes, poule unique en aller simple (15 journées). */
    static final List<String> ARGENT_HOMMES = List.of(
            "RBB - IBAA | DC ARROW - P GROUND | BBC T - RISING STARS | TEAM A6 - OBC | GSPM - ST BERNARD | BAT - PHÉNIX "
                    + "| BKC - IVESTP | ESPOIRS - AUC",
            "P GROUND - RBB | RISING STARS - IBAA | OBC - DC ARROW | ST BERNARD - BBC T | PHÉNIX - TEAM A6 "
                    + "| IVESTP - GSPM | AUC - BAT | ESPOIRS - BKC",
            "RBB - RISING STARS | P GROUND - OBC | IBAA - ST BERNARD | DC ARROW - PHÉNIX | BBC T - IVESTP "
                    + "| TEAM A6 - AUC | GSPM - ESPOIRS | BAT - BKC",
            "OBC - RBB | ST BERNARD - RISING STARS | PHÉNIX - P GROUND | IVESTP - IBAA | AUC - DC ARROW "
                    + "| ESPOIRS - BBC T | BKC - TEAM A6 | BAT - GSPM",
            "RBB - ST BERNARD | OBC - PHÉNIX | RISING STARS - IVESTP | P GROUND - AUC | IBAA - ESPOIRS "
                    + "| DC ARROW - BKC | BBC T - BAT | TEAM A6 - GSPM",
            "PHÉNIX - RBB | IVESTP - ST BERNARD | AUC - OBC | ESPOIRS - RISING STARS | BKC - P GROUND "
                    + "| BAT - IBAA | GSPM - DC ARROW | TEAM A6 - BBC T",
            "RBB - IVESTP | PHÉNIX - AUC | ST BERNARD - ESPOIRS | OBC - BKC | RISING STARS - BAT | P GROUND - GSPM "
                    + "| IBAA - TEAM A6 | DC ARROW - BBC T",
            "AUC - RBB | ESPOIRS - IVESTP | BKC - PHÉNIX | BAT - ST BERNARD | GSPM - OBC | TEAM A6 - RISING STARS "
                    + "| BBC T - P GROUND | DC ARROW - IBAA",
            "RBB - ESPOIRS | AUC - BKC | IVESTP - BAT | PHÉNIX - GSPM | ST BERNARD - TEAM A6 | OBC - BBC T "
                    + "| RISING STARS - DC ARROW | P GROUND - IBAA",
            "BKC - RBB | BAT - ESPOIRS | GSPM - AUC | TEAM A6 - IVESTP | BBC T - PHÉNIX | DC ARROW - ST BERNARD "
                    + "| IBAA - OBC | P GROUND - RISING STARS",
            "RBB - BAT | BKC - GSPM | ESPOIRS - TEAM A6 | AUC - BBC T | IVESTP - DC ARROW | PHÉNIX - IBAA "
                    + "| ST BERNARD - P GROUND | OBC - RISING STARS",
            "GSPM - RBB | TEAM A6 - BAT | BBC T - BKC | DC ARROW - ESPOIRS | IBAA - AUC | P GROUND - IVESTP "
                    + "| RISING STARS - PHÉNIX | OBC - ST BERNARD",
            "RBB - TEAM A6 | GSPM - BBC T | BAT - DC ARROW | BKC - IBAA | ESPOIRS - P GROUND | AUC - RISING STARS "
                    + "| IVESTP - OBC | PHÉNIX - ST BERNARD",
            "BBC T - RBB | DC ARROW - TEAM A6 | IBAA - GSPM | P GROUND - BAT | RISING STARS - BKC | OBC - ESPOIRS "
                    + "| ST BERNARD - AUC | PHÉNIX - IVESTP",
            "RBB - DC ARROW | BBC T - IBAA | TEAM A6 - P GROUND | GSPM - RISING STARS | BAT - OBC | BKC - ST BERNARD "
                    + "| ESPOIRS - PHÉNIX | AUC - IVESTP");

    /** Ligue d'Argent Dames : 12 équipes, poule unique en aller simple (11 journées). */
    static final List<String> ARGENT_DAMES = List.of(
            // Le PDF écrit « UE3A - BBC T » (UE3A deux fois, U16 CI et INDENIE absentes), et INDENIE ne rencontre
            // U16 CI à aucune autre journée. Sens du match inconnu : INDENIE reçoit (5 réceptions sur 11 sinon).
            "DC ARROW - NBA | DON BOSCO - UA | WARRIORS - VOLTAIRE | NATIONAL - BETHANY BC | UE3A - AC TIGERS "
                    + "| INDENIE - U16/17",
            "UA - DC ARROW | VOLTAIRE - NBA | BETHANY BC - DON BOSCO | AC TIGERS - WARRIORS | U16/17 - NATIONAL "
                    + "| INDENIE - UE3A",
            "DC ARROW - VOLTAIRE | UA - BETHANY BC | NBA - AC TIGERS | DON BOSCO - U16/17 | WARRIORS - INDENIE "
                    + "| NATIONAL - UE3A",
            "BETHANY BC - DC ARROW | AC TIGERS - VOLTAIRE | U16/17 - UA | INDENIE - NBA | UE3A - DON BOSCO "
                    + "| NATIONAL - WARRIORS",
            "DC ARROW - AC TIGERS | BETHANY BC - U16/17 | VOLTAIRE - INDENIE | UA - UE3A | NBA - NATIONAL "
                    + "| DON BOSCO - WARRIORS",
            "U16/17 - DC ARROW | INDENIE - AC TIGERS | UE3A - BETHANY BC | NATIONAL - VOLTAIRE | WARRIORS - UA "
                    + "| DON BOSCO - NBA",
            "DC ARROW - INDENIE | U16/17 - UE3A | AC TIGERS - NATIONAL | BETHANY BC - WARRIORS | VOLTAIRE - DON BOSCO "
                    + "| UA - NBA",
            "UE3A - DC ARROW | NATIONAL - INDENIE | WARRIORS - U16/17 | DON BOSCO - AC TIGERS | NBA - BETHANY BC "
                    + "| UA - VOLTAIRE",
            "DC ARROW - NATIONAL | UE3A - WARRIORS | INDENIE - DON BOSCO | U16/17 - NBA | AC TIGERS - UA "
                    + "| BETHANY BC - VOLTAIRE",
            "WARRIORS - DC ARROW | DON BOSCO - NATIONAL | NBA - UE3A | UA - INDENIE | VOLTAIRE - U16/17 "
                    + "| BETHANY BC - AC TIGERS",
            "DC ARROW - DON BOSCO | WARRIORS - NBA | NATIONAL - UA | UE3A - VOLTAIRE | INDENIE - BETHANY BC "
                    + "| U16/17 - AC TIGERS");

    /** Une journée du programme : liste des affiches {domicile, extérieur}. */
    static List<String[]> journee(String ligne) {
        return Arrays.stream(ligne.split("\\|")).map(String::strip).map(m -> {
            String[] equipes = m.split(" - ");
            if (equipes.length != 2) {
                throw new IllegalStateException("Affiche illisible dans le programme : " + m);
            }
            return new String[]{equipes[0].strip(), equipes[1].strip()};
        }).toList();
    }
}
