
package de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.mappers;

import static org.assertj.core.api.Assertions.assertThat;

import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Filmvorfuehrung;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Status;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.model.FilmEntity;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.model.FilmvorfuehrungEntity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FilmvorfuehrungEntityMapperTest {

    // Eindeutige Test-ID der Filmvorführung.Damit prüfen wir, ob die ID beim Mapping erhalten bleibt.
    private static final UUID VORFUEHRUNG_ID =
            UUID.fromString("c3b5a2f0-8c1e-4d6b-9a7e-1f2d3c4b5a69");

    // Eindeutige Test-ID des Films. Damit prüfen wir, ob die Film-ID korrekt übernommen wird.
    private static final UUID FILM_ID =
            UUID.fromString("a1b2c3d4-1234-4567-8901-123456789012");

    // Erstellt den Mapper, der die Entity in ein Domain-Objekt umwandelt.
    private final FilmvorfuehrungEntityMapper mapper =
            new FilmvorfuehrungEntityMapper();

    private FilmvorfuehrungEntity erstelleTestEntity() {

        // Eindeutige Film-ID und Filmdaten erstellen.
        FilmEntity film = new FilmEntity(
                FILM_ID,
                142,
                "Alles steht Kopf"
        );

        // Erstellt eine Filmvorführung mit gültigen Pflichtfeldern.
        return new FilmvorfuehrungEntity(
                VORFUEHRUNG_ID,              // ID der Filmvorführung
                LocalDateTime.of(2026, 12, 2, 18, 0), // Geplanter Beginn
                null,                        // Tatsächlicher Beginn
                1,                           // Saal
                Status.GEPLANT,              // Status
                0,                           // Werbelaufzeit
                film,                        // Zugehöriger Film
                new ArrayList<>()            // Keine Unterbrechungen
        );
    }

    // Testet, ob die ID der Filmvorführung korrekt übernommen wird.
    @Test
    void uebernimmtVorfuehrungId() {

        // Erstellt die Test-Entity.
        FilmvorfuehrungEntity entity = erstelleTestEntity();

        // Wandelt die Entity in ein Domain-Objekt um.
        Filmvorfuehrung domain = mapper.toDomain(entity);

        // Vergleicht die ID des Domain-Objekts mit der ursprünglichen Test-ID.
        assertThat(domain.getId().uuid())
                .isEqualTo(VORFUEHRUNG_ID);
    }

    // Testet, ob die ID des zugehörigen Films korrekt übernommen wird.
    @Test
    void uebernimmtFilmId() {

        // Erstellt die Test-Entity.
        FilmvorfuehrungEntity entity = erstelleTestEntity();

        // Wandelt die Entity in ein Domain-Objekt um.
        Filmvorfuehrung domain = mapper.toDomain(entity);

        // Vergleicht die Film-ID des Domain-Objekts mit der ursprünglichen Film-ID.
        assertThat(domain.getFilmId().uuid())
                .isEqualTo(FILM_ID);
    }
}
