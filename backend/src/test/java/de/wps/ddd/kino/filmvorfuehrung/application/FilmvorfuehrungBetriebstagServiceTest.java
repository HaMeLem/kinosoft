package de.wps.ddd.kino.filmvorfuehrung.application;

import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.FilmvorfuehrungRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class FilmvorfuehrungBetriebstagServiceTest {

    private final FilmvorfuehrungRepository vorfuehrungRepository =
            mock(FilmvorfuehrungRepository.class);

    private final FilmRepository filmRepository =
            mock(FilmRepository.class);

    private final FilmvorfuehrungService service =
            new FilmvorfuehrungService(
                    vorfuehrungRepository,
                    filmRepository,
                    Clock.systemDefaultZone()
            );

    @Test
    void betriebstagEndetAmFolgetag() {
        LocalDate datum = LocalDate.of(2026, 12, 2);

        LocalDateTime beginn = LocalDateTime.of(2026, 12, 2, 8, 0);
        LocalDateTime ende = LocalDateTime.of(2026, 12, 3, 3, 0);

        when(vorfuehrungRepository.holeImZeitraum(beginn, ende))
                .thenReturn(List.of());

        var ergebnis = service.holeFilmvorfuehrungenFuerBetriebstag(datum);

        //assertFalse(ergebnis.filmvorfuehrungen().isEmpty());

        // Prüft die berechneten Zeitgrenzen des Betriebstages.
        verify(vorfuehrungRepository).holeImZeitraum(beginn, ende);
        verifyNoInteractions(filmRepository);
    }

    @Test
    void betriebstagFunktioniertAuchAmSonntag() {
        LocalDate datum = LocalDate.of(2026, 12, 6);

        LocalDateTime beginn = LocalDateTime.of(2026, 12, 6, 8, 0);
        LocalDateTime ende = LocalDateTime.of(2026, 12, 7, 3, 0);

        when(vorfuehrungRepository.holeImZeitraum(beginn, ende))
                .thenReturn(List.of());

        var ergebnis = service.holeFilmvorfuehrungenFuerBetriebstag(datum);

        //assertTrue(ergebnis.isEmpty());

        // Prüft den Betriebstag über den Wochenwechsel.
        verify(vorfuehrungRepository).holeImZeitraum(beginn, ende);
        verifyNoInteractions(filmRepository);
    }
}
