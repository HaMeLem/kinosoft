package de.wps.ddd.kino.filmvorfuehrung.application;

import java.time.*;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import de.wps.ddd.kino.common.error.RessourceNichtGefunden;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.TatsaechlicherBeginn;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechung;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsbeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsende;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Filmvorfuehrung;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.FilmvorfuehrungRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.UnterbrechungResponseDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.UnterbrechungBeendenRequestDto;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.web.UnterbrechungBeginnenRequestDto;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmRepository;

import java.util.List;

@ExtendWith(MockitoExtension.class)
class FilmvorfuehrungServiceTest {

    @Mock
    private FilmvorfuehrungRepository filmvorfuehrungRepository;

    @Mock
    private FilmRepository filmRepository;

    @InjectMocks
    private FilmvorfuehrungService filmvorfuehrungService;

    private UnterbrechungBeginnenRequestDto unterbrechungBeginnenRequestDto;
    private UnterbrechungBeendenRequestDto unterbrechungBeendenRequestDto;
    private Filmvorfuehrung filmvorfuehrung;
    private Map<UnterbrechungId,Unterbrechung> unterbrechungen;
    private UnterbrechungId unterbrechungId;
    private UnterbrechungId falscheUnterbrechungId;
    private VorfuehrungId vorfuehrungId;
    private VorfuehrungId falscheVorfuehrungId;
    private Unterbrechungsbeginn unterbrechungsbeginn1;
    private Unterbrechungsende unterbrechungsende1;
    private Unterbrechung unterbrechung;

    @BeforeEach 
    void setUp() {
        unterbrechungId = UnterbrechungId.neu();
        falscheUnterbrechungId = UnterbrechungId.neu();
        vorfuehrungId = VorfuehrungId.neu();
        falscheVorfuehrungId = VorfuehrungId.neu();
        unterbrechungsbeginn1 = new Unterbrechungsbeginn(LocalDateTime.of(2026,11,22,17,20));
        unterbrechungsende1 = new Unterbrechungsende(LocalDateTime.of(2026,11,22,17,22));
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

        // Prüft die berechneten Öffnungs- und Schließzeiten.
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

        // Prüft die Zeiten über den Wochenwechsel.
        assertThat(ergebnis.oeffnet()).isEqualTo(beginn);
        assertThat(ergebnis.schliesst()).isEqualTo(ende);
        assertThat(ergebnis.filmvorfuehrungen()).isEmpty();

        verify(filmvorfuehrungRepository).holeImZeitraum(beginn, ende);
        verifyNoInteractions(filmRepository);
    }

    @Test
    void starteFilmvorfuehrungErfolgreich() {

        //Eine VorfuehrungId und einen festen Startzeitpunkt erzeugen.
        VorfuehrungId vorfuehrungId = new VorfuehrungId(UUID.randomUUID());
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-12T14:00:00Z"),
                ZoneId.of("Europe/Berlin")
        );

        TatsaechlicherBeginn erwarteterBeginn =
                new TatsaechlicherBeginn(LocalDateTime.now(clock));

        // Service mit gemockten Repositories und fester Uhrzeit initialisieren
        FilmvorfuehrungService service = new FilmvorfuehrungService(
                filmvorfuehrungRepository, filmRepository, clock
        );

        // Simulieren, dass die Filmvorführung im Repository gefunden wird
        Filmvorfuehrung filmvorfuehrung = mock(Filmvorfuehrung.class);

        when(filmvorfuehrungRepository.hole(vorfuehrungId))
                .thenReturn(Optional.of(filmvorfuehrung));

        //Die Filmvorführung über den Service starten
        Filmvorfuehrung gestarteteVorfuehrung =
                service.starteFilmvorfuehrung(vorfuehrungId);

        //Überprüfen, dass die Filmvorführung geladen, gestartet und gespeichert wurde
        verify(filmvorfuehrungRepository).hole(vorfuehrungId);
        verify(filmvorfuehrung).starte(erwarteterBeginn);
        verify(filmvorfuehrungRepository).speichere(filmvorfuehrung);

        // Überprüfen, dass die gestartete Filmvorführung zurückgegeben wird
        assertSame(filmvorfuehrung, gestarteteVorfuehrung);
    }

    @Test
    void starteFilmvorfuehrungWennNichtVorhanden() {

        VorfuehrungId vorfuehrungId = new VorfuehrungId(UUID.randomUUID());

        // Simulieren, dass das Repository keine Filmvorführung zur ID findet
        when(filmvorfuehrungRepository.hole(vorfuehrungId))
                .thenReturn(Optional.empty());

        // Überprüfen, dass der Service die erwartete Exception wirft
        assertThrows(
                RessourceNichtGefunden.class,
                () -> filmvorfuehrungService.starteFilmvorfuehrung(vorfuehrungId)
        );

        // Überprüfen, dass das Repository mit der korrekten ID aufgerufen wurde
        verify(filmvorfuehrungRepository).hole(vorfuehrungId);

        // Überprüfen, dass im Fehlerfall keine Filmvorführung gespeichert wird
        verify(filmvorfuehrungRepository, never()).speichere(any());
    }

    /*
    @Test 
    void speichereUnterbrechungsbeginn(){
        // Arrange
        unterbrechungsbeginn1 = new Unterbrechungsbeginn(LocalDateTime.of(2026,11,22,17,20));
        unterbrechungBeginnenRequestDto = new UnterbrechungBeginnenRequestDto(
            vorfuehrungId,
            unterbrechungsbeginn1
        );
        //when(filmvorfuehrungRepository.hole(vorfuehrungId)).thenReturn(Optional.of(filmvorfuehrung));
        
        // Act
        UnterbrechungResponseDto responseDto = filmvorfuehrungService.unterbrechungsbeginnSpeichern(unterbrechungBeginnenRequestDto);
        
        // Assert
        ArgumentCaptor<Unterbrechung> captor = ArgumentCaptor.forClass(Unterbrechung.class);
        verify(unterbrechungen).put(unterbrechungId,captor.capture());
        Unterbrechung gespeicherteUnterbrechung = captor.getValue();
        assertThat(gespeicherteUnterbrechung.getUnterbrechungId()).isEqualTo(unterbrechungId);
        assertThat(gespeicherteUnterbrechung.getUnterbrechungsbeginn()).isEqualTo(unterbrechungsbeginn1);
        assertThat(responseDto.vorfuehrungId()).isEqualTo(vorfuehrungId);
        assertThat(responseDto.unterbrechungId()).isEqualTo(unterbrechungId);
    }

    @Test 
    void speichereUnterbrechungsende(){
        // Arrange
        
    }
    */
}
