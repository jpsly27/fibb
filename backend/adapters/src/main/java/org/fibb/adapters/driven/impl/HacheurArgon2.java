package org.fibb.adapters.driven.impl;

import org.fibb.adapters.securite.ServiceSatureException;
import org.fibb.domain.ports.driven.HacheurMotDePasse;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Mots de passe hachés en Argon2id (comme etudiants-ci). Chaque calcul réserve 16 Mo : au plus
 * {@value #CALCULS_SIMULTANES} à la fois, les suivants attendent leur tour puis sont refusés (503).
 */
@Component
public class HacheurArgon2 implements HacheurMotDePasse {

    static final int CALCULS_SIMULTANES = 4;
    static final int ATTENTE_MAX_S = 10;

    private final Argon2PasswordEncoder encodeur = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    private final Semaphore places = new Semaphore(CALCULS_SIMULTANES, true);

    @Override
    public String hacher(String motDePasse) {
        return borne(() -> encodeur.encode(motDePasse));
    }

    @Override
    public boolean correspond(String motDePasse, String hache) {
        return borne(() -> encodeur.matches(motDePasse, hache));
    }

    private <T> T borne(Supplier<T> calcul) {
        boolean obtenu;
        try {
            obtenu = places.tryAcquire(ATTENTE_MAX_S, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            obtenu = false;
        }
        if (!obtenu) {
            throw new ServiceSatureException("Le service de connexion est très sollicité : réessayez dans un instant.");
        }
        try {
            return calcul.get();
        } finally {
            places.release();
        }
    }
}
