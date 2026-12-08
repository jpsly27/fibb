package org.fibb.domain.models.commun;

import java.util.List;
import java.util.function.Function;

public record Page<T>(List<T> elements, int page, int taille, long total) {

    public int pages() {
        return taille == 0 ? 0 : (int) Math.ceil((double) total / taille);
    }

    public <R> Page<R> map(Function<T, R> f) {
        return new Page<>(elements.stream().map(f).toList(), page, taille, total);
    }
}
