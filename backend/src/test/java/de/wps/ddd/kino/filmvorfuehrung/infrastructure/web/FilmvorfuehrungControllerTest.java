package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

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

    private Werbelaufzeit werbelaufzeit = new Werbelaufzeit(15);
    private LocalDateTime geplantesEnde = LocalDateTime.of(2026,12,2,10,15);

    @Test
    void gibtBetriebstagMitOeffnungszeitenUndFilmvorfuehrungenZurueck() {

        LocalDate datum = LocalDate.of(2026, 12, 2);
        LocalDateTime beginn = datum.atTime(8, 0);
        LocalDateTime ende = datum.plusDays(1).atTime(3, 0);

        FilmvorfuehrungResponseDto filmvorfuehrung = new FilmvorfuehrungResponseDto(
                VorfuehrungId.neu(),
                new GeplanterBeginn(datum.atTime(18, 0)),
                null,
                geplantesEnde,
                Saal.KLEINER_SAAL,
                Status.GEPLANT,
                werbelaufzeit,
                new Filmtitel("Testfilm"),
                new Filmlaufzeit(120),
                Map.of()
        );

        when(service.holeFilmvorfuehrungenFuerBetriebstag(datum))
                .thenReturn(new BetriebstagResponseDto(
                        beginn,
                        ende,
                        List.of(filmvorfuehrung)
                ));

        var ergebnis = controller.holeFilmvorfuehrungenFuerBetriebstag(datum);
        /*
        // Zeitgrenzen und Datum prüfen.
        assertEquals(beginn, ergebnis.oeffnet());
        assertEquals(ende, ergebnis.schliesst());

        // Prüfen, ob die Vorführung korrekt übernommen wurde.
        assertEquals(1, ergebnis.filmvorfuehrungen().size());

        var dto = ergebnis.filmvorfuehrungen().getFirst();

        assertEquals(filmvorfuehrung.id(), dto.id());
        assertEquals("Testfilm", dto.filmtitel().titel());
        assertEquals(120, dto.filmlaufzeit().minuten());
        assertEquals(Status.GEPLANT, dto.status());

        verify(service).holeFilmvorfuehrungenFuerBetriebstag(datum); */
    }
}