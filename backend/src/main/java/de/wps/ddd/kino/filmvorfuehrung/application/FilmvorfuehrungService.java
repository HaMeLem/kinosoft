package de.wps.ddd.kino.filmvorfuehrung.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import java.util.Map;

import org.springframework.http.HttpStatus;
import de.wps.ddd.kino.common.error.RessourceNichtGefunden;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import de.wps.ddd.kino.common.domain.Kinooeffnungszeiten;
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
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.BetriebstagResponseDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.BetriebstagResponseDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.FilmvorfuehrungResponseDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.VorfuehrungFortsetzenResponseDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.VorfuehrungUnterbrechenResponseDto;
import org.springframework.transaction.annotation.Transactional;


@ApplicationService 
@Service 
public class FilmvorfuehrungService {

    private final FilmvorfuehrungRepository filmvorfuehrungRepository;
    private final FilmRepository filmRepository;
    private final Clock clock;

    public FilmvorfuehrungService(FilmvorfuehrungRepository filmvorfuehrungRepository, FilmRepository filmRepository,  Clock clock) {
        this.filmvorfuehrungRepository = filmvorfuehrungRepository;
        this.filmRepository = filmRepository;
        this.clock = clock;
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
                    }
                    else {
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

    /**
     * Startet eine Filmvorführung zum aktuellen Zeitpunkt (tatsächlicher Beginn)
     * und speichert ihren Status als laufend.
     */
    @Transactional
    public Filmvorfuehrung starteFilmvorfuehrung(VorfuehrungId vorfuehrungId) {

        // Holt Filmvorführung über ID aus dem Repo
        Optional<Filmvorfuehrung> filmvorfuehrungOptional =
                filmvorfuehrungRepository.hole(vorfuehrungId);

        // Löst eine Exception aus, wenn keine Filmvorführung gefunden wurde
        RessourceNichtGefunden.wenn(
                filmvorfuehrungOptional.isEmpty(),
                "Vorführung mit der ID " + vorfuehrungId + " nicht gefunden"
        );

        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungOptional.get();

        // Ermittelt aktuellen Zeitpunkt -> Value Object des tatsächlichen Beginns
        TatsaechlicherBeginn beginn =
                new TatsaechlicherBeginn(LocalDateTime.now(clock));

        // Startet die Filmvorführung über das Domänenobjekt, speichert und return zum Controller
        filmvorfuehrung.starte(beginn);
        filmvorfuehrungRepository.speichere(filmvorfuehrung);
        return filmvorfuehrung;
    }

    /* --------------- Unterbrechungen --------------- */
    @Transactional
    public VorfuehrungUnterbrechenResponseDto speichereUnterbrechungsbeginn(VorfuehrungId vorfuehrungId) {
          
        // Holt die Filmvorfuehrung mit der Id 
        Optional<Filmvorfuehrung> filmvorfuehrungOptional = filmvorfuehrungRepository.hole(vorfuehrungId);
        if(filmvorfuehrungOptional.isEmpty()){
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, 
                "Vorfuehrung mit der ID " + vorfuehrungId + " nicht vorhanden");
        }
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungOptional.get();

        // Neue Unterbrechung mit Id und Beginn erstellen
        UnterbrechungId unterbrechungId = UnterbrechungId.neu();
        Unterbrechungsbeginn unterbrechungsbeginn = new Unterbrechungsbeginn(LocalDateTime.now());
        Unterbrechung unterbrechung = new Unterbrechung(unterbrechungId, unterbrechungsbeginn);

        // Speichert die neue Unterbrechung und setzt den Vorführungsstatus auf Unterbrochen
        filmvorfuehrung.unterbrecheFilmvorfuehrung(unterbrechung);
        filmvorfuehrungRepository.speichere(filmvorfuehrung);
          
        // FilmvorfuehrungId, UnterbrechungId und Unterbrechungsbeginn soll zurueck ans Frontend
        VorfuehrungUnterbrechenResponseDto responseDto = new VorfuehrungUnterbrechenResponseDto(vorfuehrungId, unterbrechungId, unterbrechungsbeginn);
        return responseDto;
    }

    @Transactional
    public VorfuehrungFortsetzenResponseDto speichereUnterbrechungsende(VorfuehrungId vorfuehrungId, UnterbrechungId unterbrechungId) {

        // Prüft und holt die Filmvorführung über die Id
        Optional<Filmvorfuehrung> filmvorfuehrungOptional = filmvorfuehrungRepository.hole(vorfuehrungId);
        if(filmvorfuehrungOptional.isEmpty()){
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, 
                "Vorfuehrung mit der ID " + vorfuehrungId + " nicht vorhanden");
        }
        Filmvorfuehrung filmvorfuehrung = filmvorfuehrungOptional.get();

        // Prüft, ob es eine Unterbrechung mit der UnterbrechungId gibt
        Map<UnterbrechungId,Unterbrechung> unterbrechungen = filmvorfuehrung.getUnterbrechungen();
        if(!(unterbrechungen.containsKey(unterbrechungId))) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, 
                "Unterbrechung mit der ID " + unterbrechungId + " nicht vorhanden");
        }

        /* Speichert Unterbrechungsende, ändert Vorführungsstatus und
        prüft, dass die Unterbrechung nicht schon ein Unterbrechungsende hat */
        Unterbrechung unterbrechung = unterbrechungen.get(unterbrechungId);
        if((unterbrechung.getUnterbrechungsende()) == null) {
            Unterbrechungsende unterbrechungsende = new Unterbrechungsende(LocalDateTime.now());
            unterbrechung.unterbrechungsendeSpeichern(unterbrechungsende);
            filmvorfuehrung.setzeFilmvorfuehrungFort(unterbrechung);
            filmvorfuehrungRepository.speichere(filmvorfuehrung);
        } else {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Unterbrechung mit der ID " + unterbrechungId + " hat bereits einen Endzeitpunkt");
        }

        // Erstellt das DTO und gibt es zurück
        VorfuehrungFortsetzenResponseDto responseDto = new VorfuehrungFortsetzenResponseDto(
            vorfuehrungId, 
            unterbrechungId, 
            unterbrechung.getUnterbrechungsende());
        return responseDto;
    }
}