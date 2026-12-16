package de.wps.ddd.kino.filmvorfuehrung.application;

import java.util.Map;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import de.wps.ddd.kino.common.domain.Kinooeffnungszeiten;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.BetriebstagResponseDto;
import de.wps.ddd.kino.common.architecture.ApplicationService;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Film;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmId;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechung;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsbeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsende;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Filmvorfuehrung;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.FilmvorfuehrungRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Saal;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Status;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.BetriebstagResponseDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.FilmvorfuehrungResponseDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.VorfuehrungUnterbrechenRequestDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.VorfuehrungUnterbrechenResponseDto;


@ApplicationService 
@Service 
public class FilmvorfuehrungService {

    private final FilmvorfuehrungRepository filmvorfuehrungRepository;
    private final FilmRepository filmRepository;

    public FilmvorfuehrungService(FilmvorfuehrungRepository filmvorfuehrungRepository, FilmRepository filmRepository) {
        this.filmvorfuehrungRepository = filmvorfuehrungRepository;
        this.filmRepository = filmRepository;
    }

    public FilmvorfuehrungResponseDto holeFilmvorfuehrungMitVorfuehrungId(VorfuehrungId vorfuehrungId) {
        // Holt die Filmvorführung aus dem Filmvorführungsrepo
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungRepository.hole(vorfuehrungId)
            .orElseThrow(() -> new RuntimeException("Vorführung mit der ID " + vorfuehrungId + " nicht gefunden"));
        
        // Holt den Film aus dem Filmrepo
        Film film = holeFilmMitVorfuehrungId(vorfuehrungId);
        
        // Gibt das Dto zurück
        FilmvorfuehrungResponseDto dto = new FilmvorfuehrungResponseDto(
            vorfuehrungId,
            filmvorfuehrung.getGeplanterBeginn(),
            filmvorfuehrung.getTatsaechlicherBeginn(),
            filmvorfuehrung.geplantesEnde(film.getFilmlaufzeit()),
            filmvorfuehrung.getSaal(),
            filmvorfuehrung.getStatus(),
            filmvorfuehrung.getWerbelaufzeit(),
            film.getFilmtitel(),
            film.getFilmlaufzeit(),
            filmvorfuehrung.getUnterbrechungen()
        );
        return dto;
    }

    public BetriebstagResponseDto holeFilmvorfuehrungenFuerBetriebstag(LocalDate datum) {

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

        LocalDateTime finalEnde = ende;
        List<FilmvorfuehrungResponseDto> filmvorfuehrungenBetriebstag = vorfuehrungen.stream()
                .map(vorfuehrung -> {
                    Film film = holeFilmMitVorfuehrungId(vorfuehrung.getId());

                    if(vorfuehrung.geplantesEnde(film.getFilmlaufzeit()).isBefore(finalEnde)) {
                        return new FilmvorfuehrungResponseDto(
                                vorfuehrung.getId(),
                                vorfuehrung.getGeplanterBeginn(),
                                vorfuehrung.getTatsaechlicherBeginn(),
                                vorfuehrung.geplantesEnde(film.getFilmlaufzeit()),
                                vorfuehrung.getSaal(),
                                vorfuehrung.getStatus(),
                                vorfuehrung.getWerbelaufzeit(),
                                film.getFilmtitel(),
                                film.getFilmlaufzeit(),
                                vorfuehrung.getUnterbrechungen()
                        );
                    } else {
                        return null;
                    }
                })
                .toList();
        return new BetriebstagResponseDto(
                beginn,
                ende,
                filmvorfuehrungenBetriebstag
        );
    }

    public Film holeFilmMitVorfuehrungId(VorfuehrungId vorfuehrungId) {
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungRepository.hole(vorfuehrungId)
            .orElseThrow(() -> new RuntimeException("Vorführung mit der ID " + vorfuehrungId + " nicht gefunden"));
        
        FilmId filmId = filmvorfuehrung.getFilmId();
        Film film = filmRepository.hole(filmId)
            .orElseThrow(() -> new RuntimeException("Film mit der ID " + filmId + " nicht gefunden"));
        return film;
    }

    // Holt alle Kinosäle
    public List<Saal> holeAlleSaele(){
        List<Saal> alleSaele = Saal.alleSaele();
        if(alleSaele.isEmpty()){
            throw new NoSuchElementException("Keine Kinosäle vorhanden");
        }
        return alleSaele;
    }

    /* --------------- Unterbrechungen --------------- */

    public VorfuehrungUnterbrechenResponseDto unterbrechungsbeginnSpeichern(VorfuehrungUnterbrechenRequestDto requestDto) {
          
        VorfuehrungId vorfuehrungId = requestDto.vorfuehrungId();
          
        // Holt die Filmvorfuehrung mit der Id des Dto
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungRepository.hole(vorfuehrungId)
            .orElseThrow(() -> new RuntimeException("Vorführung mit der ID " + vorfuehrungId + " nicht gefunden"));
            
        // Neue Unterbrechung mit Id und Beginn erstellen
        UnterbrechungId unterbrechungId = UnterbrechungId.neu();
        Unterbrechungsbeginn unterbrechungsbeginn = new Unterbrechungsbeginn(LocalDateTime.now());
        Unterbrechung unterbrechung = new Unterbrechung(unterbrechungId, unterbrechungsbeginn);

        // Speichert die neue Unterbrechung und setzt den Vorführungsstatus auf Unterbrochen
        filmvorfuehrung.unterbrecheFilmvorfuehrung(unterbrechung);
          
        // FilmvorfuehrungId, UnterbrechungId und Unterbrechungsbeginn soll zurueck ans Frontend
        VorfuehrungUnterbrechenResponseDto responseDto = new VorfuehrungUnterbrechenResponseDto(vorfuehrungId, unterbrechungId, unterbrechungsbeginn);
        return responseDto;
    }
/*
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