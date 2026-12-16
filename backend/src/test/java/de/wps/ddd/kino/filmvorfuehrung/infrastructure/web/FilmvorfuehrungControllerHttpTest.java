package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import de.wps.ddd.kino.common.error.RessourceNichtGefunden;
import de.wps.ddd.kino.filmvorfuehrung.application.FilmvorfuehrungService;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmlaufzeit;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmtitel;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = FilmvorfuehrungController.class)
@AutoConfigureMockMvc(addFilters = false)
class FilmvorfuehrungControllerHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FilmvorfuehrungService filmvorfuehrungService;

    private Werbelaufzeit werbelaufzeit = new Werbelaufzeit(15);
    private LocalDateTime geplantesEnde = LocalDateTime.of(2026,12,2,10,15);

    @Test
    void liefertBetriebstagMitOeffnungszeitenUndVorstellungen() throws Exception {

        LocalDate datum = LocalDate.of(2026, 12, 2);
        var beginn = datum.atTime(8, 0);
        var ende = datum.plusDays(1).atTime(3, 0);
        LocalDateTime geplantesEnde = LocalDateTime.of(2026,12,2,20,15);

        // Eine Beispielvorführung für die API-Antwort erstellen.
        var vorfuehrungId = VorfuehrungId.neu();

        var vorfuehrung = new FilmvorfuehrungResponseDto(
                vorfuehrungId,
                new GeplanterBeginn(datum.atTime(18, 0)),
                null,
                geplantesEnde,
                Saal.KLEINER_SAAL,
                Status.GEPLANT,
                new Werbelaufzeit(15),
                new Filmtitel("Testfilm"),
                new Filmlaufzeit(120),
                Map.of()
        );

        when(filmvorfuehrungService.holeFilmvorfuehrungenFuerBetriebstag(datum))
                .thenReturn(new BetriebstagResponseDto(
                        beginn,
                        ende,
                        List.of(vorfuehrung)
                ));

        // Bestehende REST-API weiterhin überprüfen.
        mockMvc.perform(get("/api/intern/filmvorfuehrungen")
                        .param("datum", "2026-12-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.oeffnet").value("2026-12-02T08:00:00"))
                .andExpect(jsonPath("$.schliesst").value("2026-12-03T03:00:00"))
                .andExpect(jsonPath("$.filmvorfuehrungen.length()").value(1))
                .andExpect(jsonPath("$.filmvorfuehrungen[0].id.uuid")
                        .value(vorfuehrungId.uuid().toString()))
                .andExpect(jsonPath("$.filmvorfuehrungen[0].filmtitel.titel")
                        .value("Testfilm"))
                .andExpect(jsonPath("$.filmvorfuehrungen[0].filmlaufzeit.minuten")
                        .value(120))
                .andExpect(jsonPath("$.filmvorfuehrungen[0].status")
                        .value("GEPLANT"));

        verify(filmvorfuehrungService)
                .holeFilmvorfuehrungenFuerBetriebstag(datum);
    }

    @Test
    void ungueltigesDatumLiefertBadRequest() throws Exception {

        // Ein ungültiges Datumsformat muss abgelehnt werden.
        mockMvc.perform(get("/api/intern/filmvorfuehrungen")
                        .param("datum", "ungueltig"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void starteFilmvorfuehrungErfolgreich() throws Exception {

        UUID id = UUID.randomUUID();
        VorfuehrungId vorfuehrungId = new VorfuehrungId(id);

        // Den vom Service gesetzten Beginn simulieren
        LocalDateTime beginn = LocalDateTime.of(2026, 12, 17, 14, 30);
        Filmvorfuehrung filmvorfuehrung = mock(Filmvorfuehrung.class);

        when(filmvorfuehrung.getTatsaechlicherBeginn())
                .thenReturn(new TatsaechlicherBeginn(beginn));

        when(filmvorfuehrungService.starteFilmvorfuehrung(vorfuehrungId))
                .thenReturn(filmvorfuehrung);

        mockMvc.perform(
                        post("/api/intern/filmvorfuehrungen/{vorfuehrungId}/starten", id)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tatsaechlicherBeginn")
                        .value("2026-12-17T14:30:00"));

        // Überprüfen, dass der Service genau einmal mit der korrekten ID aufgerufen wurde
        verify(filmvorfuehrungService).starteFilmvorfuehrung(vorfuehrungId);
    }

    @Test
    void starteFilmvorfuehrungWennNichtVorhanden() throws Exception {

        UUID id = UUID.randomUUID();
        VorfuehrungId vorfuehrungId = new VorfuehrungId(id);

        // Simulieren, dass der Service die angefragte Filmvorführung nicht findet
        doThrow(RessourceNichtGefunden.class)
                .when(filmvorfuehrungService)
                .starteFilmvorfuehrung(vorfuehrungId);

        // Simuliert POST Anfrage
        mockMvc.perform(
                        post("/api/intern/filmvorfuehrungen/{vorfuehrungId}/starten", id)
                )
                .andExpect(status().isNotFound());

        verify(filmvorfuehrungService).starteFilmvorfuehrung(vorfuehrungId);
    }

}