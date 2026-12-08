package org.fibb.domain.ports.driven;

public interface HacheurMotDePasse {

    String hacher(String motDePasse);

    boolean correspond(String motDePasse, String hache);
}
