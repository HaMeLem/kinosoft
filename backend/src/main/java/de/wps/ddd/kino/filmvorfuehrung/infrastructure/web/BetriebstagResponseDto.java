package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Antwort mit den Zeitgrenzen und Filmvorführungen eines Betriebstages.
public record BetriebstagResponseDto(
        LocalDate datum,
        LocalDateTime oeffnet,
        LocalDateTime schliesst,
        List<FilmvorfuehrungResponseDto> filmvorfuehrungen
) {
}