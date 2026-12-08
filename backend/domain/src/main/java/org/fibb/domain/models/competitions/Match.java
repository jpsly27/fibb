package org.fibb.domain.models.competitions;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public record Match(Long id, String competitionId, Phase phase, Integer journee, String libellePhase,
                    LocalDateTime dateHeure, String salle, Long domicileId, Long exterieurId, StatutMatch statut,
                    Integer scoreDomicile, Integer scoreExterieur, Long forfaitEquipeId, List<Periode> periodes,
                    boolean feuille, boolean demo) {

    public Match {
        periodes = periodes == null ? List.of() : List.copyOf(periodes);
    }

    public boolean joue() {
        return statut.joue() && scoreDomicile != null && scoreExterieur != null;
    }

    public boolean implique(Long equipeId) {
        return Objects.equals(domicileId, equipeId) || Objects.equals(exterieurId, equipeId);
    }

    public Long adversaire(Long equipeId) {
        return Objects.equals(domicileId, equipeId) ? exterieurId : domicileId;
    }

    public boolean domicile(Long equipeId) {
        return Objects.equals(domicileId, equipeId);
    }

    public int pointsPour(Long equipeId) {
        return domicile(equipeId) ? scoreDomicile : scoreExterieur;
    }

    public int pointsContre(Long equipeId) {
        return domicile(equipeId) ? scoreExterieur : scoreDomicile;
    }

    public Long vainqueurId() {
        if (!joue()) {
            return null;
        }
        if (statut == StatutMatch.FORFAIT && forfaitEquipeId != null) {
            return adversaire(forfaitEquipeId);
        }
        return scoreDomicile > scoreExterieur ? domicileId : scoreExterieur > scoreDomicile ? exterieurId : null;
    }

    public boolean gagnePar(Long equipeId) {
        return Objects.equals(vainqueurId(), equipeId);
    }

    /** Défaite par forfait : 0 point au classement (règlement FIBA D.1.1). */
    public boolean forfaitDe(Long equipeId) {
        return statut == StatutMatch.FORFAIT && Objects.equals(forfaitEquipeId, equipeId);
    }

    /** Nombre de prolongations jouées. */
    public int prolongations() {
        return (int) periodes.stream().filter(p -> p.numero() > 4).count();
    }
}
