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