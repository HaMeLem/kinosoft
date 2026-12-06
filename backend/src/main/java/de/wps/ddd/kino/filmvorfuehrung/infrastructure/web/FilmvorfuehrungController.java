package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import de.wps.ddd.kino.filmvorfuehrung.application.FilmvorfuehrungService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/filmvorfuehrungen")
@RequiredArgsConstructor
public class FilmvorfuehrungController {

    private final FilmvorfuehrungService filmvorfuehrungService;

    @GetMapping
    public BetriebstagResponseDto holeFilmvorfuehrungenFuerBetriebstag(
            @RequestParam LocalDate datum) {

        var betriebstag = filmvorfuehrungService.holeBetriebstag(datum);

        // Die fachlichen Daten in Web-Response-DTOs umwandeln.
        var filmvorfuehrungen = betriebstag.filmvorfuehrungen()
                .stream()
                .map(daten -> new FilmvorfuehrungResponseDto(
                        daten.id(),
                        daten.geplanterBeginn(),
                        daten.tatsaechlicherBeginn(),
                        daten.saal(),
                        daten.status(),
                        daten.filmtitel(),
                        daten.filmlaufzeit(),
                        daten.unterbrechungen()
                ))
                .toList();

        return new BetriebstagResponseDto(
                betriebstag.datum(),
                betriebstag.oeffnet(),
                betriebstag.schliesst(),
                filmvorfuehrungen
        );
    }
}