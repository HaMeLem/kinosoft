package de.wps.ddd.kino.filmvorfuehrung.application;

import java.util.Map;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import de.wps.ddd.kino.common.domain.Kinooeffnungszeiten;
import de.wps.ddd.kino.common.architecture.ApplicationService;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Film;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmId;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechung;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsende;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Filmvorfuehrung;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.FilmvorfuehrungRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.UnterbrechungResponseDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.UnterbrechungBeendenRequestDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.UnterbrechungBeginnenRequestDto;


@ApplicationService 
@Service 
public class FilmvorfuehrungService {

    private final FilmvorfuehrungRepository filmvorfuehrungRepository;
    private final FilmRepository filmRepository;

    public FilmvorfuehrungService(FilmvorfuehrungRepository filmvorfuehrungRepository, FilmRepository filmRepository) {
        this.filmvorfuehrungRepository = filmvorfuehrungRepository;
        this.filmRepository = filmRepository;
    }

    public FilmvorfuehrungDaten holeFilmvorfuehrungMitVorfuehrungId(VorfuehrungId vorfuehrungId) {
        // Holt die Filmvorführung aus dem Filmvorführungsrepo
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungRepository.hole(vorfuehrungId)
            .orElseThrow(() -> new RuntimeException("Vorführung mit der ID " + vorfuehrungId + " nicht gefunden"));
        
        // Holt den Film aus dem Filmrepo
        FilmId filmId = filmvorfuehrung.getFilmId();
        Film film = filmRepository.hole(filmId)
            .orElseThrow(() -> new RuntimeException("Film mit der ID " + filmId + " nicht gefunden"));

        // Fachliche Daten der Filmvorführung zusammenstellen.
        FilmvorfuehrungDaten dto = new FilmvorfuehrungDaten(
            vorfuehrungId,
            filmvorfuehrung.getGeplanterBeginn(),
            filmvorfuehrung.getTatsaechlicherBeginn(),
            filmvorfuehrung.getSaal(),
            filmvorfuehrung.getStatus(),
            film.getFilmtitel(),
            film.getFilmlaufzeit(),
            filmvorfuehrung.getUnterbrechungen()
        );
        return dto;
    }

    public BetriebstagDaten holeBetriebstag(LocalDate datum) {

        // Passende Kinoöffnungszeiten zum Wochentag bestimmen.
        Kinooeffnungszeiten oeffnungszeiten = switch (datum.getDayOfWeek()) {
            case MONDAY -> Kinooeffnungszeiten.MONTAG;
            case TUESDAY -> Kinooeffnungszeiten.DIENSTAG;
            case WEDNESDAY -> Kinooeffnungszeiten.MITTWOCH;
            case THURSDAY -> Kinooeffnungszeiten.DONNERSTAG;
            case FRIDAY -> Kinooeffnungszeiten.FREITAG;
            case SATURDAY -> Kinooeffnungszeiten.SAMSTAG;
            case SUNDAY -> Kinooeffnungszeiten.SONNTAG;
        };

        LocalDateTime beginn = datum.atTime(oeffnungszeiten.oeffnet());
        LocalDateTime ende = datum.atTime(oeffnungszeiten.schliesst());

        // Liegt die Schließzeit vor der Öffnungszeit oder ist sie gleich,
        // endet der Betriebstag erst am Folgetag.
        if (!ende.isAfter(beginn)) {
            ende = ende.plusDays(1);
        }

        // Nur Vorführungen laden, die im gewünschten Betriebstag beginnen.
        List<Filmvorfuehrung> vorfuehrungen =
                filmvorfuehrungRepository.holeImZeitraum(beginn, ende);

        List<FilmvorfuehrungDaten> filmvorfuehrungDaten = vorfuehrungen.stream()
                .map(vorfuehrung -> {
                    FilmId filmId = vorfuehrung.getFilmId();

                    Film film = filmRepository.hole(filmId)
                            .orElseThrow(() -> new IllegalStateException(
                                    "Film mit der ID " + filmId
                                            + " nicht gefunden"
                            ));

                    return new FilmvorfuehrungDaten(
                            vorfuehrung.getId(),
                            vorfuehrung.getGeplanterBeginn(),
                            vorfuehrung.getTatsaechlicherBeginn(),
                            vorfuehrung.getSaal(),
                            vorfuehrung.getStatus(),
                            film.getFilmtitel(),
                            film.getFilmlaufzeit(),
                            vorfuehrung.getUnterbrechungen()
                    );
                })
                .toList();
        return new BetriebstagDaten(
                datum,
                beginn,
                ende,
                filmvorfuehrungDaten
        );
    }
    // Filmvorführungen des Betriebstages als Liste bereitstellen.
    public List<FilmvorfuehrungDaten> holeFilmvorfuehrungenFuerBetriebstag(
            LocalDate datum) {

        return holeBetriebstag(datum).filmvorfuehrungen();
    }

    /* Evtl. benötigt?
    public Film holeFilmMitVorfuehrungId(VorfuehrungId vorfuehrungId) {
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungRepository.hole(vorfuehrungId)
            .orElseThrow(() -> new RuntimeException("Vorführung mit der ID " + vorfuehrungId + " nicht gefunden"));
        
        FilmId filmId = filmvorfuehrung.getFilmId();
        Film film = filmRepository.hole(filmId)
            .orElseThrow(() -> new RuntimeException("Film mit der ID " + filmId + " nicht gefunden"));
        return film;
    }
     */


    /* --------------- Unterbrechungen --------------- */
/*  Für später
    public UnterbrechungResponseDto unterbrechungsbeginnSpeichern(UnterbrechungBeginnenRequestDto requestDto) {
          
        VorfuehrungId vorfuehrungId = requestDto.vorfuehrungId();
          
        // Holt die Filmvorfuehrung mit der Id des Dto
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungRepository.hole(vorfuehrungId)
            .orElseThrow(() -> new RuntimeException("Vorführung mit der ID " + vorfuehrungId + " nicht gefunden"));

        // Neue Unterbrechung mit Id und Beginn erstellen
        UnterbrechungId unterbrechungId = UnterbrechungId.neu();
        Unterbrechung unterbrechung = new Unterbrechung(unterbrechungId, requestDto.unterbrechungsbeginn());

        // Die neue Unterbrechung speichern
        Map<UnterbrechungId,Unterbrechung> unterbrechungen = filmvorfuehrung.getUnterbrechungen();
        unterbrechungen.put(unterbrechungId, unterbrechung);
          
        // Dto mit der Id der Filmvorführung und der neuvergebenen Id der angelegten Unterbrechung zurückgeben
        UnterbrechungResponseDto responseDto = new UnterbrechungResponseDto(vorfuehrungId, unterbrechungId);
        return responseDto;
    }

    public UnterbrechungResponseDto unterbrechungsendeSpeichern(UnterbrechungBeendenRequestDto requestDto) {
          
        VorfuehrungId vorfuehrungId = requestDto.vorfuehrungId();
        UnterbrechungId unterbrechungId = requestDto.unterbrechungId();
        Unterbrechungsende unterbrechungsende = requestDto.unterbrechungsende();

        // Holt die Filmvorfuehrung mit der Id des Dto
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungRepository.hole(vorfuehrungId)
            .orElseThrow(() -> new RuntimeException("Vorführung mit der ID " + vorfuehrungId + " nicht gefunden"));

        // Holt die Unterbrechung mit der Id des Dto aus der Map und speichert das Unterbrechungsende
        Map<UnterbrechungId,Unterbrechung> unterbrechungen = filmvorfuehrung.getUnterbrechungen();
        if(unterbrechungen.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Die Filmvorführunge mit der ID " + vorfuehrungId + " hat keine Unterbrechungen");
        }
        Unterbrechung unterbrechung = unterbrechungen.get(unterbrechungId);
        unterbrechung.unterbrechungsendeSpeichern(unterbrechungsende);
        unterbrechungen.put(unterbrechungId, unterbrechung);
          
        // Dto mit der Id der Filmvorführung und der neuvergebenen Id der angelegten Unterbrechung zurückgeben
        UnterbrechungResponseDto responseDto = new UnterbrechungResponseDto(vorfuehrungId, unterbrechungId);
        return responseDto;
    }

    public Map<UnterbrechungId,Unterbrechung> holeAlleUnterbrechungenEinerFilmvorfuehrung(VorfuehrungId vorfuehrungId) {
          
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungRepository.hole(vorfuehrungId)
            .orElseThrow(() -> new RuntimeException("Vorführung mit der ID " + vorfuehrungId + " nicht gefunden"));

        Map<UnterbrechungId,Unterbrechung> unterbrechungen = filmvorfuehrung.getUnterbrechungen();
        if(unterbrechungen.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Die Filmvorführunge mit der ID " + vorfuehrungId + " hat keine Unterbrechungen");
        }
        return unterbrechungen;
    }

    public Unterbrechung holeUnterbrechungMitUnterbrechungsId(VorfuehrungId vorfuehrungId, UnterbrechungId unterbrechungId) {
          
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungRepository.hole(vorfuehrungId)
            .orElseThrow(() -> new RuntimeException("Vorführung mit der ID " + vorfuehrungId + " nicht gefunden"));
        Map<UnterbrechungId,Unterbrechung> unterbrechungen = filmvorfuehrung.getUnterbrechungen();
        if(unterbrechungen.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unterbrechung mit der ID " + unterbrechungId + " nicht gefunden");
        }
        Unterbrechung unterbrechung = unterbrechungen.get(unterbrechungId);
        return unterbrechung;
    }

 */
}