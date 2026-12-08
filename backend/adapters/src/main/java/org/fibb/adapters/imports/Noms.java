package org.fibb.adapters.imports;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Noms de joueurs du site actuel : les effectifs écrivent « NOM PRÉNOMS », les feuilles de match « PRÉNOMS NOM »
 * (avec « * » pour les titulaires). On les rapproche par l'ensemble de leurs mots.
 */
public final class Noms {

    private Noms() {
    }

    public static String sansAccents(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /** Clé de rapprochement : mots en majuscules sans accents, triés. */
    public static String cle(String nom) {
        return Arrays.stream(nettoyer(nom).toUpperCase(Locale.ROOT).split("\\s+"))
                .filter(m -> !m.isBlank()).map(Noms::sansAccents).sorted().collect(Collectors.joining(" "));
    }

    public static String nettoyer(String nom) {
        return nom == null ? "" : nom.replace("*", " ").replace(' ', ' ').replaceAll("\\s+", " ").strip();
    }

    /** « CISSE MOUHAMED BACHIR » (nom d'abord) → « Mouhamed Bachir CISSE ». */
    public static String affichageNomDabord(String nom) {
        String[] mots = nettoyer(nom).split(" ");
        if (mots.length < 2) {
            return nettoyer(nom);
        }
        String prenoms = Arrays.stream(mots, 1, mots.length).map(Noms::capitaliser).collect(Collectors.joining(" "));
        return prenoms + " " + mots[0].toUpperCase(Locale.ROOT);
    }

    /** « MOUHAMED BACHIR CISSE » (nom à la fin) → « Mouhamed Bachir CISSE ». */
    public static String affichageNomALaFin(String nom) {
        String[] mots = nettoyer(nom).split(" ");
        if (mots.length < 2) {
            return nettoyer(nom);
        }
        String prenoms = Arrays.stream(mots, 0, mots.length - 1).map(Noms::capitaliser).collect(Collectors.joining(" "));
        return prenoms + " " + mots[mots.length - 1].toUpperCase(Locale.ROOT);
    }

    /** Nom de staff : « BOUBAKARI TOURE » → « Boubakari TOURE » ; un nom déjà en casse mixte est gardé. */
    public static String capitaliserNomComplet(String nom) {
        String n = nettoyer(nom);
        return n.equals(n.toUpperCase(Locale.ROOT)) ? affichageNomALaFin(n) : n;
    }

    public static String capitaliser(String mot) {
        return Arrays.stream(mot.toLowerCase(Locale.FRENCH).split("-"))
                .map(p -> p.isEmpty() ? p : Character.toUpperCase(p.charAt(0)) + p.substring(1))
                .collect(Collectors.joining("-"));
    }

    public static String slug(String s) {
        return sansAccents(s == null ? "" : s).toLowerCase(Locale.ROOT)
                .replaceAll("['’]", "-").replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }
}
