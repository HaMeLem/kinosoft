package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import de.wps.ddd.kino.filmvorfuehrung.application.FilmvorfuehrungService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/intern/filmvorfuehrungen")
@RequiredArgsConstructor
public class FilmvorfuehrungController {

    private final FilmvorfuehrungService filmvorfuehrungService;

    @GetMapping
    public ResponseEntity<BetriebstagResponseDto> holeFilmvorfuehrungenFuerBetriebstag(
            @RequestParam LocalDate datum) {

        var betriebstag = filmvorfuehrungService
                .holeFilmvorfuehrungenFuerBetriebstag(datum);

        var filmvorfuehrungen = betriebstag.filmvorfuehrungen()
                .stream()
                .map(daten -> new FilmvorfuehrungResponseDto(
                        daten.vorfuehrung().getId(),
                        daten.vorfuehrung().getGeplanterBeginn(),
                        daten.vorfuehrung().getTatsaechlicherBeginn(),
                        daten.vorfuehrung().getSaal(),
                        daten.vorfuehrung().getStatus(),
                        daten.film().getFilmtitel(),
                        daten.film().getFilmlaufzeit(),
                        daten.vorfuehrung().getUnterbrechungen()
                ))
                .toList();

        return ResponseEntity.ok(new BetriebstagResponseDto(
                betriebstag.oeffnet(),
                betriebstag.schliesst(),
                filmvorfuehrungen
        ));
    }
}