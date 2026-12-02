package de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.mappers;

import static org.assertj.core.api.Assertions.assertThat;

import de.wps.ddd.kino.filmvorfuehrung.domain.film.Film;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmId;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmlaufzeit;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmtitel;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.model.FilmEntity;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FilmEntityMapperTest {

    // Eindeutige Test-ID des Films.
    private static final UUID FILM_ID =
            UUID.fromString("c3b5a2f0-8c1e-4d6b-9a7e-1f2d3c4b5a69");

    // Testwerte für Filmlaufzeit und Filmtitel.
    private static final int LAUFZEIT = 142;
    private static final String TITEL = "Die Verurteilten";

    // Erstellt den Mapper für die Umwandlung zwischen Domain und Entity.
    private final FilmEntityMapper mapper = new FilmEntityMapper();

    // Test 1: Prüft, ob alle Daten vom Domain-Objekt korrekt in die Datenbank-Entity übernommen werden.
    @Test
    void toEntity_uebernimmtAlleFelderDerDomain() {

        // Erstellt ein Domain-Objekt mit den festgelegten Testwerten.
        Film film = new Film(
                new FilmId(FILM_ID),
                new Filmlaufzeit(LAUFZEIT),
                new Filmtitel(TITEL)
        );

        // Wandelt das Domain-Objekt in eine Datenbank-Entity um.
        FilmEntity entity = mapper.toEntity(film);

        // Prüft, ob alle drei Werte korrekt übernommen wurden.
        assertThat(entity.getFilmId()).isEqualTo(FILM_ID);
        assertThat(entity.getFilmlaufzeit()).isEqualTo(LAUFZEIT);
        assertThat(entity.getFilmtitel()).isEqualTo(TITEL);
    }

    // Test 2: Prüft, ob alle Daten von der Datenbank-Entity korrekt in das Domain-Objekt übernommen werden.
    @Test
    void toDomain_uebernimmtAlleFelderDerEntity() {

        // Erstellt eine Datenbank-Entity mit den festgelegten Testwerten.
        FilmEntity entity = new FilmEntity(FILM_ID, LAUFZEIT, TITEL);

        // Wandelt die Entity in ein Domain-Objekt um.
        Film film = mapper.toDomain(entity);

        // Prüft, ob alle drei Werte korrekt übernommen wurden.
        assertThat(film.getFilmId().uuid()).isEqualTo(FILM_ID);
        assertThat(film.getFilmlaufzeit().minuten()).isEqualTo(LAUFZEIT);
        assertThat(film.getFilmtitel().titel()).isEqualTo(TITEL);
    }

}
