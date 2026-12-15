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

        return ResponseEntity.ok(
                filmvorfuehrungService.holeFilmvorfuehrungenFuerBetriebstag(datum)
        );
    }
}