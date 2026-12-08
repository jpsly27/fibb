package org.fibb.domain.services;

import org.fibb.domain.ddd.DomaineService;
import org.fibb.domain.exceptions.DonneesInvalidesException;
import org.fibb.domain.exceptions.IdentifiantsInvalidesException;
import org.fibb.domain.models.saisie.ActionJournal;
import org.fibb.domain.models.saisie.Compte;
import org.fibb.domain.models.saisie.EntreeJournal;
import org.fibb.domain.ports.driven.CompteRepo;
import org.fibb.domain.ports.driven.HacheurMotDePasse;
import org.fibb.domain.ports.driven.JournalRepo;
import org.fibb.domain.ports.driver.ConnexionAdmin;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Connexion au back-office. Une adresse inconnue coûte la même vérification qu'un mauvais mot de passe : ni la réponse
 * ni sa durée ne révèlent quels comptes existent.
 */
@DomaineService
public class ConnexionService implements ConnexionAdmin {

    /** Au-delà, le hachage coûterait cher pour rien : aucun mot de passe n'est aussi long. */
    static final int LONGUEUR_MAX = 200;

    private final CompteRepo comptes;
    private final HacheurMotDePasse hacheur;
    private final JournalRepo journal;
    private final Clock horloge;
    private volatile String leurre;

    public ConnexionService(CompteRepo comptes, HacheurMotDePasse hacheur, JournalRepo journal, Clock horloge) {
        this.comptes = comptes;
        this.hacheur = hacheur;
        this.journal = journal;
        this.horloge = horloge;
    }

    @Override
    public Compte connecter(String email, String motDePasse) {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isEmpty()) {
            throw new DonneesInvalidesException("CHAMPS_MANQUANTS", "Saisissez votre adresse e-mail et votre mot de passe.");
        }
        if (motDePasse.length() > LONGUEUR_MAX) {
            throw new IdentifiantsInvalidesException();
        }
        Optional<Compte> compte = comptes.parEmail(email.trim());
        boolean correspond = hacheur.correspond(motDePasse, compte.map(Compte::motDePasseHache).orElseGet(this::leurre));
        if (compte.isEmpty() || !correspond || !compte.get().actif()) {
            throw new IdentifiantsInvalidesException();
        }
        Compte c = compte.get();
        Instant maintenant = horloge.instant();
        comptes.connexionReussie(c.id(), maintenant);
        journal.ajouter(new EntreeJournal(null, maintenant, c.id(), c.nom(), ActionJournal.CONNEXION, null,
                "Connexion au back-office (" + c.role().libelle().toLowerCase() + ")"));
        return c;
    }

    @Override
    public Optional<Compte> compteActif(Long id) {
        return id == null ? Optional.empty() : comptes.parId(id).filter(Compte::actif);
    }

    private String leurre() {
        if (leurre == null) {
            leurre = hacheur.hacher(UUID.randomUUID().toString());
        }
        return leurre;
    }
}
