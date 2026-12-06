package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import de.wps.ddd.kino.filmvorfuehrung.application.BetriebstagDaten;
import de.wps.ddd.kino.filmvorfuehrung.application.FilmvorfuehrungDaten;
import de.wps.ddd.kino.filmvorfuehrung.application.FilmvorfuehrungService;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmlaufzeit;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmtitel;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.*;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FilmvorfuehrungControllerTest {

    private final FilmvorfuehrungService service =
            mock(FilmvorfuehrungService.class);

    private final FilmvorfuehrungController controller =
            new FilmvorfuehrungController(service);

    @Test
    void gibtBetriebstagMitOeffnungszeitenUndFilmvorfuehrungenZurueck() {

        LocalDate datum = LocalDate.of(2026, 12, 2);
        LocalDateTime beginn = datum.atTime(8, 0);
        LocalDateTime ende = datum.plusDays(1).atTime(3, 0);

        FilmvorfuehrungDaten filmvorfuehrung = new FilmvorfuehrungDaten(
                VorfuehrungId.neu(),
                new GeplanterBeginn(datum.atTime(18, 0)),
                null,
                Saal.KLEINER_SAAL,
                Status.GEPLANT,
                new Filmtitel("Testfilm"),
                new Filmlaufzeit(120),
                Map.of()
        );

        when(service.holeBetriebstag(datum))
                .thenReturn(new BetriebstagDaten(
                        datum,
                        beginn,
                        ende,
                        List.of(filmvorfuehrung)
                ));

        var ergebnis = controller.holeFilmvorfuehrungenFuerBetriebstag(datum);

        // Zeitgrenzen und Datum prüfen.
        assertEquals(datum, ergebnis.datum());
        assertEquals(beginn, ergebnis.oeffnet());
        assertEquals(ende, ergebnis.schliesst());

        // Prüfen, ob die Vorführung korrekt übernommen wurde.
        assertEquals(1, ergebnis.filmvorfuehrungen().size());

        var dto = ergebnis.filmvorfuehrungen().get(0);

        assertEquals(filmvorfuehrung.id(), dto.id());
        assertEquals("Testfilm", dto.filmtitel().titel());
        assertEquals(120, dto.filmlaufzeit().minuten());
        assertEquals(Status.GEPLANT, dto.status());

        verify(service).holeBetriebstag(datum);
    }
}