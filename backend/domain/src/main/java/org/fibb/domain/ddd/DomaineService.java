package org.fibb.domain.ddd;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marque un service du domaine. Les adaptateurs l'enregistrent comme bean Spring
 * (voir DomainConfiguration) sans que le domaine dépende de Spring.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface DomaineService {
}
