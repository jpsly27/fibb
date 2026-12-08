package org.fibb.domain.models.stats;

final class Calculs {

    private Calculs() {
    }

    static Double pourcentage(int reussis, int tentes) {
        return tentes == 0 ? null : arrondi(100.0 * reussis / tentes);
    }

    static double arrondi(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
