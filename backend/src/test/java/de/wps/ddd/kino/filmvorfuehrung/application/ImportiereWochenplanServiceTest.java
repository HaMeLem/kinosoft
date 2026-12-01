package de.wps.ddd.kino.filmvorfuehrung.application;

import de.wps.ddd.kino.filmvorfuehrung.domain.film.*;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Filmvorfuehrung;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.FilmvorfuehrungRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Saal;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;
import de.wps.ddd.kino.wochenplanung.WochenplanDto;
import de.wps.ddd.kino.wochenplanung.application.Wochenplanauskunft;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ImportiereWochenplanServiceTest {

    @Mock
    private Wochenplanauskunft wochenplanauskunft;

    @Mock
    private FilmvorfuehrungRepository filmvorfuehrungRepository;

    @Mock
    private FilmRepository filmRepository;

    private ImportiereWochenplanService importService;

    // Erstellt vor jedem Test einen neuen Service mit simulierten Abhängigkeiten
    @BeforeEach
    void setUp() {
        importService = new ImportiereWochenplanService(
                wochenplanauskunft,
                filmvorfuehrungRepository,
                filmRepository
        );
    }

    /**
     * Prüft, ob die Filme und Filmvorstellungen eines Wochenplans
     * korrekt in die Domäne Filmvorführung importiert werden.
     * Es wird dabei auch geprüft, ob die Filmvorführungen unabhängig
     * von der Reihenfolge der importierten Filme richtig zugeordnet werden.
     */
    @Test
    void importiereFilmeUndFilmvorstellungen() {

        // Testdaten und Verhalten der Mocks werden vorbereitet
        var filmId1 = FilmId.neu();
        var filmId2 = FilmId.neu();

        var vorstellungId1 = UUID.randomUUID();
        var vorstellungId2 = UUID.randomUUID();

        var start1 = LocalDateTime.of(2026, 11, 2, 15, 0);
        var start2 = LocalDateTime.of(2026, 11, 3, 20, 0);

        // Erstellt einen Wochenplan mit zwei Filmen und zwei Vorstellungen.
        var wochenplan = new WochenplanDto(
                List.of(film("Film 1", 120), film("Film 2", 95)),
                List.of(
                        vorstellung(vorstellungId1, "Film 1", "kleiner Saal", start1),
                        vorstellung(vorstellungId2, "Film 2", "großer Saal", start2)
                )
        );

        when(wochenplanauskunft.holeWochenplan(2026, 45))
                .thenReturn(wochenplan);

        // Simuliert das Hinzufügen der Filme zum FilmRepository.
        when(filmRepository.fuegeFilmeHinzu(anyList())).thenAnswer(invocation -> {

            // Liest das erste Argument des Repository-Aufrufs aus -> enthält die vom Service erzeugten Filmobjekte
            List<Film> neueFilme = invocation.getArgument(0);

            // Prüft, ob beide Filme mit den korrekten Titeln, in erwarteten Reihenfolge übergeben werden
            assertThat(neueFilme)
                    .extracting(film -> film.getFilmtitel().titel())
                    .containsExactly("Film 1", "Film 2");

            // Simuliert Rückgabe der importierten Filme mit ihren IDs
            // Reihenfolge wird absichtlich umgekehrt -> stellt sicher, dass Zuordnung der Vorstellungen anhand der Filmtitel statt der Listenposition erfolgt
            return List.of(
                    new Film(filmId2, neueFilme.get(1).getFilmlaufzeit(), neueFilme.get(1).getFilmtitel()),
                    new Film(filmId1, neueFilme.get(0).getFilmlaufzeit(), neueFilme.get(0).getFilmtitel())
            );
        });

        //Führt den tatsächlichen Wochenplanimport aus
        importService.importiere(2026, 45);

        // ArgumentCaptor ermöglicht nachträglich Zugriff auf die Filmvorführungen, die dem Repo übergeben wurden
        ArgumentCaptor<Filmvorfuehrung> captor =
                ArgumentCaptor.forClass(Filmvorfuehrung.class);

        // Prüft, ob das Repository genau zweimal (Wochenplan oben mit 2 Beispielen) aufgerufen wurde
        // Die dabei übergebenen Objekte werden abgefangen
        verify(filmvorfuehrungRepository, times(2))
                .fuegeVorfuehrungHinzu(captor.capture());

        // Ruft die abgefangenen Filmvorführungen ab
        var gespeicherte = captor.getAllValues();
        assertThat(gespeicherte).hasSize(2);

        // Prüft die korrekte Übernahme von VorstellungID, geplanter Beginn, Saal und der zugehörigen FilmID
        assertThat(gespeicherte.get(0).getId()).isEqualTo(new VorfuehrungId(vorstellungId1));
        assertThat(gespeicherte.get(0).getGeplanterBeginn().zeitpunkt()).isEqualTo(start1);
        assertThat(gespeicherte.get(0).getSaal()).isEqualTo(Saal.KLEINER_SAAL);
        assertThat(gespeicherte.get(0).getFilmId()).isEqualTo(filmId1);

        assertThat(gespeicherte.get(1).getId()).isEqualTo(new VorfuehrungId(vorstellungId2));
        assertThat(gespeicherte.get(1).getGeplanterBeginn().zeitpunkt()).isEqualTo(start2);
        assertThat(gespeicherte.get(1).getSaal()).isEqualTo(Saal.GROSSER_SAAL);
        assertThat(gespeicherte.get(1).getFilmId()).isEqualTo(filmId2);

        // Stellt sicher, dass der Wochenplan genau einmal mit korrektem Jahr und KW angefragt wurde
        verify(wochenplanauskunft).holeWochenplan(2026, 45);
    }

    /**
     * Prüft, ob ein Fehler der Wochenplanauskunft unverändert weitergegeben wird
     */
    @Test
    void erstelleNichtBeiFehlendemWochenplan() {

        // Domäne Wochenplan liefert Fehler statt eines Wochenplans
        var fehler = new IllegalArgumentException("Wochenplan existiert nicht");
        when(wochenplanauskunft.holeWochenplan(2026, 45)).thenThrow(fehler);

        assertThatThrownBy(() -> importService.importiere(2026, 45))
                .isSameAs(fehler);

        // Da kein Wochenplan vorliegt, dürfen weder FilmRepo noch FilmvorfuehrungRepo aufgerufen werden
        verifyNoInteractions(filmRepository, filmvorfuehrungRepository);
    }

    /**
     * Prüft, ob der Import einer Filmvorführung verhindert wird,
     * wenn kein zugehöriger importierter Film gefunden werden kann.
     */
    @Test
    void werfeFehlerWennFilmZurVorstellungNichtImportiert() {

        // Inkonsistenten Wochenplan: Vorstellung verweist auf einen Film, der nicht in der Filmliste des Wochenplans enthalten ist
        var wochenplan = new WochenplanDto(
                List.of(film("Film 1", 120)),
                List.of(vorstellung(
                        UUID.randomUUID(), "Fehlender Film", "kleiner Saal",
                        LocalDateTime.of(2026, 11, 2, 15, 0)
                ))
        );

        // Die Wochenplanauskunft liefert den inkonsistenten Wochenplan
        when(wochenplanauskunft.holeWochenplan(2026, 45))
                .thenReturn(wochenplan);

        // Das FilmRepo liefert eine leere Liste zurück -> es gibt keinen Film zum Zuordnen
        when(filmRepository.fuegeFilmeHinzu(anyList()))
                .thenReturn(List.of());


        assertThatThrownBy(() -> importService.importiere(2026, 45))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Kein importierter Film gefunden: Fehlender Film");

        // Eine Filmvorführung ohne zugehörigen Film darf nicht an das Repository übergeben werden
        verifyNoInteractions(filmvorfuehrungRepository);
    }

    /**
     * Prüft, ob eine Filmvorstellung mit einem unbekannten Saalnamen beim Import abgelehnt wird.
     */
    @Test
    void werfeFehlerBeiUnbekanntemSaal() {

        // Wochenplan mit gültigem Film, aber einem ungültigen Saal
        var wochenplan = new WochenplanDto(
                List.of(film("Film 1", 120)),
                List.of(vorstellung(
                        UUID.randomUUID(), "Film 1", "Unbekannter Saal",
                        LocalDateTime.of(2026, 11, 2, 15, 0)
                ))
        );

        var filmId = FilmId.neu();

        when(wochenplanauskunft.holeWochenplan(2026, 45))
                .thenReturn(wochenplan);

        // Simuliert einen erfolgreichen Filmimport, um gezielt die Verarbeitung des unbekannten Saals zu testen.
        when(filmRepository.fuegeFilmeHinzu(anyList()))
                .thenReturn(List.of(new Film(
                        filmId, new Filmlaufzeit(120), new Filmtitel("Film 1")
                )));

        // Prüft, ob der unbekannte Saalname erkannt und abgefangen wird
        assertThatThrownBy(() -> importService.importiere(2026, 45))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unbekannter Saalname: Unbekannter Saal");

        // Filmvorführung mit ungültigem Saal darf nicht an das Repository übergeben werden.
        verifyNoInteractions(filmvorfuehrungRepository);
    }

    /**
     * Hilfsmethode zur Erstellung eines FilmDto für die Tests.
     * Nur der Titel und die Laufzeit werden individuell festgelegt.
     * Die übrigen Attribute werden mit festen Testwerten befüllt.
     */
    private static WochenplanDto.FilmDto film(String titel, int laufzeit) {
        return new WochenplanDto.FilmDto(
                titel, laufzeit, "", 12, "", "Genre", "", "", "Deutsch"
        );
    }

    /**
     * Hilfsmethode zur Erstellung eines VorstellungDto für die Tests.
     * Das geplante Ende wird für die Testdaten pauschal auf
     * zwei Stunden nach dem geplanten Beginn gesetzt.
     */
    private static WochenplanDto.VorstellungDto vorstellung(
            UUID id, String filmTitel, String saal, LocalDateTime start
    ) {
        return new WochenplanDto.VorstellungDto(
                id, filmTitel, saal, "Kategorie", start, start.plusHours(2)
        );
    }

}
