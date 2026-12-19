package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import de.wps.ddd.kino.filmvorfuehrung.application.FilmvorfuehrungService;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Saal;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.VorfuehrungFortsetzenResponseDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.VorfuehrungUnterbrechenResponseDto;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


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

    @PostMapping("filmvorfuehrungen/{vorfuehrungId}/unterbrechen")
    public ResponseEntity<VorfuehrungUnterbrechenResponseDto> unterbrecheFilmvorfuehrung(
            @PathVariable UUID vorfuehrungId) {
        VorfuehrungUnterbrechenResponseDto responseDto = filmvorfuehrungService.speichereUnterbrechungsbeginn(new VorfuehrungId(vorfuehrungId));
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
    }

    @PostMapping("filmvorfuehrungen/{vorfuehrungId}/{unterbrechungId}/fortsetzen")
    public ResponseEntity<VorfuehrungFortsetzenResponseDto> setzeFilmvorfuehrungFort(
            @PathVariable UUID vorfuehrungId,
            @PathVariable UUID unterbrechungId) {
        VorfuehrungFortsetzenResponseDto responseDto = filmvorfuehrungService.speichereUnterbrechungsende(
            new VorfuehrungId(vorfuehrungId),
            new UnterbrechungId(unterbrechungId));
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
    }

    @GetMapping("/filmvorfuehrungen/{vorfuehrungId}")
    public ResponseEntity<FilmvorfuehrungResponseDto> holeFilmvorfuehrungMitId(
            @PathVariable UUID vorfuehrungId) {
                FilmvorfuehrungResponseDto responseDto = filmvorfuehrungService.holeFilmvorfuehrungMitVorfuehrungId(new VorfuehrungId(vorfuehrungId));
        return ResponseEntity.status(HttpStatus.OK).body(responseDto);
    }
}