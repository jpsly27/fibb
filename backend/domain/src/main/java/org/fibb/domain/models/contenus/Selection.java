package org.fibb.domain.models.contenus;

import org.fibb.domain.models.referentiel.Genre;

import java.util.List;

/**
 * Sélection nationale d'une catégorie (Seniors, U20, U18, U16) et d'un genre. Les « Éléphants » (hommes) et
 * les « Éléphantes » (dames).
 */
public record Selection(String id, Genre genre, String categorie, String nom, String surnom, String entraineur,
                        String description, int ordre, boolean demo, List<JoueurSelection> joueurs,
                        List<MatchInternational> matchs) {

    public record JoueurSelection(String nom, Integer numero, String poste, Integer tailleCm, Integer age,
                                  String club, Media photo, boolean demo) {
    }

    public record MatchInternational(Long id, String competition, java.time.LocalDate date, String lieu,
                                     String adversaire, Integer scoreCiv, Integer scoreAdversaire, boolean domicile,
                                     boolean demo) {
    }
}
