package de.wps.ddd.kino.filmvorfuehrung.application;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import de.wps.ddd.kino.filmvorfuehrung.domain.film.Film;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmId;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmlaufzeit;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmtitel;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechung;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Filmvorfuehrung;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.FilmvorfuehrungRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.GeplanterBeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Saal;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Status;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.TatsaechlicherBeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.FilmvorfuehrungResponseDto;

@ExtendWith(MockitoExtension.class)
class FilmvorfuehrungServiceTest {

    @Mock 
    private FilmvorfuehrungRepository filmvorfuehrungRepository;

    @Mock 
    private FilmRepository filmRepository;

    @InjectMocks 
    private FilmvorfuehrungService filmvorfuehrungService;

    private Filmvorfuehrung filmvorfuehrung;
    private Film film;
    private FilmvorfuehrungResponseDto filmvorfuehrungResponseDto;
    private VorfuehrungId vorfuehrungId = VorfuehrungId.neu();
    private GeplanterBeginn geplanterBeginn = new GeplanterBeginn(LocalDateTime.of(2026,12,9,17,15));
    private TatsaechlicherBeginn tatsaechlicherBeginn = null;
    private Saal saal = Saal.KLEINER_SAAL;
    private Status status = Status.GEPLANT;
    private FilmId filmId = FilmId.neu();
    private Filmtitel filmtitel = new Filmtitel("Ein Film");
    private Filmlaufzeit filmlaufzeit = new Filmlaufzeit(105);
    private VorfuehrungId falscheVorfuehrungId =  VorfuehrungId.neu();
    private Map<UnterbrechungId,Unterbrechung> unterbrechungen;


    @BeforeEach 
    void setUp() {
        filmvorfuehrung = new Filmvorfuehrung(
            vorfuehrungId, 
            geplanterBeginn,
            tatsaechlicherBeginn,
            saal, 
            status,
            filmId,
            unterbrechungen);
        film = new Film(
            filmId,
            filmlaufzeit,
            filmtitel);
        filmvorfuehrungResponseDto = new FilmvorfuehrungResponseDto(
            vorfuehrungId,
            geplanterBeginn,
            tatsaechlicherBeginn,
            saal,
            status,
            filmtitel,
            filmlaufzeit,
            unterbrechungen
        );
    }

    @Test 
    void holeFilmMitVorfuehrungId_findetFilmvorfuehrungUndGibtFilmZurueck(){
        // Arrange
        when(filmvorfuehrungRepository.hole(vorfuehrungId)).thenReturn(Optional.of(filmvorfuehrung));
        when(filmRepository.hole(filmId)).thenReturn(Optional.of(film));

        // Act und Assert
        Film geholterFilm = filmvorfuehrungService.holeFilmMitVorfuehrungId(vorfuehrungId);
        assertThat(geholterFilm).isEqualTo(film);
    }

    @Test 
    void holeFilmMitVorfuehrungId_findetFilmvorfuehrungNicht(){

        // Act und Assert
        assertThatThrownBy(() -> filmvorfuehrungService.holeFilmMitVorfuehrungId(falscheVorfuehrungId))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("Vorführung mit der ID " + falscheVorfuehrungId + " nicht gefunden");        
    }

    @Test 
    void holeFilmvorfuehrungMitVorfuehrungId_findetFilmvorfuehrungNicht(){

        // Act und Assert
        assertThatThrownBy(() -> filmvorfuehrungService.holeFilmvorfuehrungMitVorfuehrungId(falscheVorfuehrungId))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("Vorführung mit der ID " + falscheVorfuehrungId + " nicht gefunden");        
    }

    @Test
    void holeFilmvorfuehrungMitVorfuehrungId_findetFilmvorfuehrungUndGibtDtoZurueck(){
        // Arrange
        when(filmvorfuehrungRepository.hole(vorfuehrungId)).thenReturn(Optional.of(filmvorfuehrung));
        when(filmRepository.hole(filmId)).thenReturn(Optional.of(film));

        // Act und Assert
        FilmvorfuehrungResponseDto responseDto = filmvorfuehrungService.holeFilmvorfuehrungMitVorfuehrungId(vorfuehrungId);
        assertThat(responseDto).isEqualTo(filmvorfuehrungResponseDto);
    }

    @Test
    void betriebstagEndetAmFolgetag() {
        LocalDate datum = LocalDate.of(2026, 12, 2);
        LocalDateTime beginn = datum.atTime(8, 0);
        LocalDateTime ende = datum.plusDays(1).atTime(3, 0);

        when(filmvorfuehrungRepository.holeImZeitraum(beginn, ende))
                .thenReturn(List.of());

        var ergebnis = filmvorfuehrungService
                .holeFilmvorfuehrungenFuerBetriebstag(datum);

        assertThat(ergebnis.oeffnet()).isEqualTo(beginn);
        assertThat(ergebnis.schliesst()).isEqualTo(ende);
        assertThat(ergebnis.filmvorfuehrungen()).isEmpty();

        verify(filmvorfuehrungRepository).holeImZeitraum(beginn, ende);
        verifyNoInteractions(filmRepository);
    }

    @Test
    void betriebstagFunktioniertAuchAmSonntag() {
        LocalDate datum = LocalDate.of(2026, 12, 6);
        LocalDateTime beginn = datum.atTime(8, 0);
        LocalDateTime ende = datum.plusDays(1).atTime(3, 0);

        when(filmvorfuehrungRepository.holeImZeitraum(beginn, ende))
                .thenReturn(List.of());

        var ergebnis = filmvorfuehrungService
                .holeFilmvorfuehrungenFuerBetriebstag(datum);

        assertThat(ergebnis.oeffnet()).isEqualTo(beginn);
        assertThat(ergebnis.schliesst()).isEqualTo(ende);
        assertThat(ergebnis.filmvorfuehrungen()).isEmpty();

        verify(filmvorfuehrungRepository).holeImZeitraum(beginn, ende);
        verifyNoInteractions(filmRepository);
    }

}
