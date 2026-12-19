package de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence;

import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmId;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechung;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsbeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsende;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Filmvorfuehrung;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.FilmvorfuehrungRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.GeplanterBeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Saal;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Status;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.model.FilmEntity;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.repositories.FilmJpaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class FilmvorfuehrungRepositoryIntegrationTest {

    @Autowired
    private FilmvorfuehrungRepository filmvorfuehrungRepository;

    @Autowired
    private FilmJpaRepository filmJpaRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void speichereUndHole_bewahrtFilmvorfuehrungMitUnterbrechungen() {
        var filmId = FilmId.neu();
        speichereFilm(filmId);
        var vorfuehrungId = VorfuehrungId.neu();
        var ersteUnterbrechung = unterbrechung(
                LocalDateTime.of(2026, 12, 5, 20, 10),
                LocalDateTime.of(2026, 12, 5, 20, 20));
        var zweiteUnterbrechung = unterbrechung(
                LocalDateTime.of(2026, 12, 5, 20, 45),
                null);
        var filmvorfuehrung = filmvorfuehrung(
                vorfuehrungId,
                filmId,
                Map.of(
                        ersteUnterbrechung.getUnterbrechungId(), ersteUnterbrechung,
                        zweiteUnterbrechung.getUnterbrechungId(), zweiteUnterbrechung));

        filmvorfuehrungRepository.speichere(filmvorfuehrung);
        entityManager.flush();
        entityManager.clear();

        var geladen = filmvorfuehrungRepository.hole(vorfuehrungId).orElseThrow();

        assertThat(geladen.getId()).isEqualTo(vorfuehrungId);
        assertThat(geladen.getFilmId()).isEqualTo(filmId);
        assertThat(geladen.getUnterbrechungen()).containsOnlyKeys(
                ersteUnterbrechung.getUnterbrechungId(),
                zweiteUnterbrechung.getUnterbrechungId());
        assertThat(geladen.getUnterbrechungen().get(ersteUnterbrechung.getUnterbrechungId())
                .getUnterbrechungsbeginn().zeitpunkt())
                .isEqualTo(LocalDateTime.of(2026, 12, 5, 20, 10));
        assertThat(geladen.getUnterbrechungen().get(ersteUnterbrechung.getUnterbrechungId())
                .getUnterbrechungsende().zeitpunkt().truncatedTo(ChronoUnit.SECONDS))
                .isEqualTo(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        assertThat(geladen.getUnterbrechungen().get(zweiteUnterbrechung.getUnterbrechungId())
                .getUnterbrechungsbeginn().zeitpunkt())
                .isEqualTo(LocalDateTime.of(2026, 12, 5, 20, 45));
        assertThat(geladen.getUnterbrechungen().get(zweiteUnterbrechung.getUnterbrechungId())
                .getUnterbrechungsende())
                .isNull();
    }

    @Test
    void speichere_entfernteUnterbrechungenWerdenAlsOrphansGeloescht() {
        var filmId = FilmId.neu();
        speichereFilm(filmId);
        var vorfuehrungId = VorfuehrungId.neu();
        var verbleibendeUnterbrechung = unterbrechung(
                LocalDateTime.of(2026, 12, 5, 20, 10),
                LocalDateTime.of(2026, 12, 5, 20, 20));
        var zuEntfernendeUnterbrechung = unterbrechung(
                LocalDateTime.of(2026, 12, 5, 20, 45),
                null);

        filmvorfuehrungRepository.speichere(filmvorfuehrung(
                vorfuehrungId,
                filmId,
                Map.of(
                        verbleibendeUnterbrechung.getUnterbrechungId(), verbleibendeUnterbrechung,
                        zuEntfernendeUnterbrechung.getUnterbrechungId(), zuEntfernendeUnterbrechung)));
        entityManager.flush();
        entityManager.clear();

        filmvorfuehrungRepository.speichere(filmvorfuehrung(
                vorfuehrungId,
                filmId,
                Map.of(verbleibendeUnterbrechung.getUnterbrechungId(), verbleibendeUnterbrechung)));
        entityManager.flush();
        entityManager.clear();

        var geladen = filmvorfuehrungRepository.hole(vorfuehrungId).orElseThrow();
        var gespeicherteUnterbrechungen = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM filmvorfuehrung.unterbrechungen WHERE vorfuehrung_id = ?",
                Long.class,
                vorfuehrungId.uuid());

        assertThat(geladen.getUnterbrechungen()).containsOnlyKeys(
                verbleibendeUnterbrechung.getUnterbrechungId());
        assertThat(gespeicherteUnterbrechungen).isEqualTo(1);
    }

    private void speichereFilm(FilmId filmId) {
        filmJpaRepository.save(new FilmEntity(filmId.uuid(), 120, "Testfilm"));
    }

    private Filmvorfuehrung filmvorfuehrung(
            VorfuehrungId vorfuehrungId,
            FilmId filmId,
            Map<UnterbrechungId, Unterbrechung> unterbrechungen) {
        return new Filmvorfuehrung(
                vorfuehrungId,
                new GeplanterBeginn(LocalDateTime.of(2026, 12, 5, 19, 30)),
                null,
                Saal.KLEINER_SAAL,
                Status.GEPLANT,
                filmId,
                unterbrechungen);
    }

    private Unterbrechung unterbrechung(LocalDateTime beginn, LocalDateTime ende) {
        var unterbrechung = new Unterbrechung(
                UnterbrechungId.neu(),
                new Unterbrechungsbeginn(beginn));
        if (ende != null) {
            unterbrechung.speichereUnterbrechungsende();
        }
        return unterbrechung;
    }
}
