package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import de.wps.ddd.kino.filmvorfuehrung.application.FilmvorfuehrungService;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Saal;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/intern")
@RequiredArgsConstructor
public class FilmvorfuehrungController {

    private final FilmvorfuehrungService filmvorfuehrungService;

    @GetMapping("/filmvorfuehrungen")
    public ResponseEntity<BetriebstagResponseDto> holeFilmvorfuehrungenFuerBetriebstag(
            @RequestParam LocalDate datum) {
        return ResponseEntity.ok(filmvorfuehrungService.holeFilmvorfuehrungenFuerBetriebstag(datum));
    }

    @GetMapping("/kinosaele")
    public ResponseEntity<List<Saal>> holeAlleKinoSaele (){
        return ResponseEntity.ok(filmvorfuehrungService.holeAlleSaele());
    }

    @PostMapping("/filmvorfuehrungen/{vorfuehrungId}/starten")
    public ResponseEntity<FilmvorfuehrungStartResponseDto> starteFilmvorfuehrung(@PathVariable UUID vorfuehrungId) {
        {
            // Vorführung starten und die gestartete Vorführung entgegennehmen
            var filmvorfuehrung = filmvorfuehrungService.starteFilmvorfuehrung(
                    new VorfuehrungId(vorfuehrungId)
            );

            // Den im Service gesetzten Beginn an das Frontend zurückgeben
            var antwort = new FilmvorfuehrungStartResponseDto(
                    filmvorfuehrung.getTatsaechlicherBeginn().zeitpunkt()
            );

            return ResponseEntity.ok(antwort);
        }
    }
}