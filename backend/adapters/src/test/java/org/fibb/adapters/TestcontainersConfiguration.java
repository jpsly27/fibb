package org.fibb.adapters;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/**
 * PostgreSQL jetable (même version que docker-compose.yml) et horloge figée : la saison de démonstration simule les
 * matchs antérieurs à « aujourd'hui », les tests doivent donc toujours voir la même date.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    public static final Instant AUJOURDHUI = Instant.parse("2026-12-07T12:00:00Z");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:16-alpine");
    }

    @Bean
    @Primary
    Clock horlogeFigee() {
        return Clock.fixed(AUJOURDHUI, ZoneId.of("Africa/Abidjan"));
    }
}
