package org.fibb.domain.ports.driven;

import org.fibb.domain.models.saisie.EntreeJournal;

import java.util.List;

public interface JournalRepo {

    void ajouter(EntreeJournal entree);

    /** Les plus récentes d'abord ; {@code matchId} nul : tout le journal. */
    List<EntreeJournal> derniers(int limite, Long matchId);
}
