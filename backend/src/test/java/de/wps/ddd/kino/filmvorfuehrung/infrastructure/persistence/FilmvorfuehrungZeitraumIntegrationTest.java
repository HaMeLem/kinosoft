package de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence;

import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmId;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.*;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.model.FilmEntity;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.repositories.FilmJpaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integrationstest für die Zeitraumabfrage aus US3.4.
 * Prüft die Betriebstagsgrenzen mit der Persistenz aus US3.7.
 */
@SpringBootTest
@Transactional
class FilmvorfuehrungZeitraumIntegrationTest {

    @Autowired
    private FilmvorfuehrungRepository filmvorfuehrungRepository;

    @Autowired
    private FilmJpaRepository filmJpaRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void holeImZeitraum_beruecksichtigtBetriebstagsgrenzen() {

        // Film als Voraussetzung für die Speicherung der Filmvorführungen anlegen.
        FilmId filmId = FilmId.neu();
        filmJpaRepository.save(
                new FilmEntity(filmId.uuid(), 120, "Testfilm")
        );

        VorfuehrungId vorOeffnung = VorfuehrungId.neu();
        VorfuehrungId beiOeffnung = VorfuehrungId.neu();
        VorfuehrungId vorSchliessung = VorfuehrungId.neu();
        VorfuehrungId beiSchliessung = VorfuehrungId.neu();

        // Vier Filmvorführungen an den Zeitgrenzen speichern.
        filmvorfuehrungRepository.speichere(vorfuehrung(
                vorOeffnung, filmId,
                LocalDateTime.of(2026, 12, 2, 7, 59)
        ));

        filmvorfuehrungRepository.speichere(vorfuehrung(
                beiOeffnung, filmId,
                LocalDateTime.of(2026, 12, 2, 8, 0)
        ));

        filmvorfuehrungRepository.speichere(vorfuehrung(
                vorSchliessung, filmId,
                LocalDateTime.of(2026, 12, 3, 2, 59)
        ));

        filmvorfuehrungRepository.speichere(vorfuehrung(
                beiSchliessung, filmId,
                LocalDateTime.of(2026, 12, 3, 3, 0)
        ));

        // Datenbankänderungen schreiben und JPA-Cache leeren.
        entityManager.flush();
        entityManager.clear();

        // Betriebstag: 02.12.2026, 08:00 bis 03.12.2026, 03:00.
        var ergebnis = filmvorfuehrungRepository.holeImZeitraum(
                LocalDateTime.of(2026, 12, 2, 8, 0),
                LocalDateTime.of(2026, 12, 3, 3, 0)
        );

        var gefundeneIds = ergebnis.stream()
                .map(Filmvorfuehrung::getId)
                .toList();

        // Beginn inklusive, Ende exklusiv.
        assertThat(gefundeneIds)
                .contains(beiOeffnung, vorSchliessung)
                .doesNotContain(vorOeffnung, beiSchliessung);
    }

    private Filmvorfuehrung vorfuehrung(
            VorfuehrungId id,
            FilmId filmId,
            LocalDateTime beginn) {

        return new Filmvorfuehrung(
                id,
                new GeplanterBeginn(beginn),
                null,
                Saal.KLEINER_SAAL,
                Status.GEPLANT,
                filmId,
                Map.of()
        );
    }
}
